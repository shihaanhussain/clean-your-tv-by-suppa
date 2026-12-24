package tv.suppa.home;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Build;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;

import java.io.BufferedInputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.concurrent.FutureTask;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * The phone as this TV's remote and keyboard: a page the TV itself serves on your own network, opened from a QR code in
 * Settings &gt; Device &amp; remote. Off until you turn it on. Only someone with the code's long random address can use it;
 * "New code" makes the old one useless. The presses go through SuppA's Home button service, so it works in every app.
 */
final class PhoneRemote {
    /** A file of its own: never in a backup. */
    static final String FILE = "phone_remote";
    private static final String ON = "on", TOKEN = "token";
    /** Always the same where it's free, so the page kept on the phone's Home Screen still works tomorrow. */
    private static final int PORT = 8766;
    /** The most letters one message takes back or adds. */
    static final int MOST = 2_000;
    /** AccessibilityServiceInfo.FLAG_INPUT_METHOD_EDITOR (API 33); SuppA compiles against an older SDK. */
    static final int FLAG_TYPE = 0x8000;

    private static PhoneRemote running;

    private final AccessibilityService service;
    private final String token;
    private final ServerSocket server;
    private final ThreadPoolExecutor pool = new ThreadPoolExecutor(6, 6, 30, TimeUnit.SECONDS, new LinkedBlockingQueue<>(32),
            r -> { Thread t = new Thread(r, "suppa-phone-remote"); t.setDaemon(true); return t; });

    // ------------------------------------------------------------------ the rules, as plain Java for the host checks

    /** Android's D-pad actions came with 13. */
    static boolean can(int sdk) { return sdk >= 33; }

    static String newToken() {
        byte[] rnd = new byte[16];
        new SecureRandom().nextBytes(rnd);
        StringBuilder b = new StringBuilder(32);
        for (byte x : rnd) b.append(String.format(Locale.ROOT, "%02x", x & 0xFF));
        return b.toString();
    }

    /** What is asked for, after the address: "/" for the page, "/k/up" for a button. Null: not the right address. */
    static String route(String target, String token) {
        if (target == null || token == null || token.length() != 32 || target.length() < 33 || target.charAt(0) != '/') return null;
        if (!MessageDigest.isEqual(target.substring(1, 33).getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) return null;
        String rest = target.substring(33);
        int q = rest.indexOf('?');
        if (q >= 0) rest = rest.substring(0, q);
        return rest.isEmpty() ? "/" : rest.charAt(0) == '/' ? rest : null;
    }

    /** AccessibilityService's global action for a button of the page; 0: none. The D-pad ones are API 33. */
    static int global(String k) {
        switch (k) {
            case "back": return AccessibilityService.GLOBAL_ACTION_BACK;
            case "up": return 16;
            case "down": return 17;
            case "left": return 18;
            case "right": return 19;
            case "ok": return 20;
            default: return 0;
        }
    }

    /** The key for a sound or play button; 0: none. */
    static int media(String k) {
        switch (k) {
            case "play": return KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;
            case "rew": return KeyEvent.KEYCODE_MEDIA_REWIND;
            case "fwd": return KeyEvent.KEYCODE_MEDIA_FAST_FORWARD;
            case "volup": return KeyEvent.KEYCODE_VOLUME_UP;
            case "voldown": return KeyEvent.KEYCODE_VOLUME_DOWN;
            case "mute": return KeyEvent.KEYCODE_VOLUME_MUTE;
            default: return 0;
        }
    }

    /** Typing comes as "how many letters to take back", a new line, and what to add. */
    static int cut(String body) {
        int nl = body.indexOf('\n');
        if (nl < 1 || !body.substring(0, nl).matches("\\d+")) return 0;
        return nl > 6 ? MOST : Math.min(MOST, Integer.parseInt(body.substring(0, nl)));
    }

    static String add(String body) {
        int nl = body.indexOf('\n');
        if (nl < 1) return "";
        String t = body.substring(nl + 1);
        return t.length() > MOST ? t.substring(0, MOST) : t;
    }

    // ------------------------------------------------------------------ on, off, its address

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(FILE, Context.MODE_PRIVATE); }

    static boolean on(Context c) { return can(Build.VERSION.SDK_INT) && prefs(c).getBoolean(ON, false); }

    static void set(Context c, boolean on) {
        SharedPreferences.Editor e = prefs(c).edit().putBoolean(ON, on);
        if (!prefs(c).contains(TOKEN)) e.putString(TOKEN, newToken());
        e.apply();
        HomeButtonService.phoneChanged();
    }

    /** Another address: a phone with the old one gets nothing any more. */
    static void newCode(Context c) {
        prefs(c).edit().putString(TOKEN, newToken()).apply();
        HomeButtonService.phoneChanged();
    }

    /** The page's address on your network, or null: not running, or no network. */
    static synchronized String url() {
        String ip = running == null ? null : PhoneSetup.localIpv4();
        return ip == null ? null : "http://" + ip + ":" + running.server.getLocalPort() + "/" + running.token;
    }

    /** Starts or stops it, as Settings has it. */
    static synchronized void sync(AccessibilityService s) {
        stop();
        if (!on(s)) return;
        try {
            running = new PhoneRemote(s, prefs(s).getString(TOKEN, ""));
        } catch (Throwable t) {
            android.util.Log.w("SuppARemote", "not started: " + t);
        }
    }

    static synchronized void stop() {
        if (running == null) return;
        try { running.server.close(); } catch (Throwable ignored) {}
        running.pool.shutdownNow();
        running = null;
    }

    private PhoneRemote(AccessibilityService s, String token) throws Exception {
        service = s;
        this.token = token;
        ServerSocket ss;
        try {
            ss = new ServerSocket();
            ss.setReuseAddress(true); // turned off and on again: the same port at once
            ss.bind(new java.net.InetSocketAddress(PORT));
        } catch (java.io.IOException busy) {
            ss = new ServerSocket(0);
        }
        server = ss;
        pool.allowCoreThreadTimeOut(true);
        Thread t = new Thread(this::accept, "suppa-phone-remote-door");
        t.setDaemon(true);
        t.start();
    }

    private void accept() {
        while (!server.isClosed()) {
            Socket s = null;
            try {
                s = server.accept();
                final Socket one = s;
                pool.execute(() -> handle(one));
            } catch (Throwable closedOrFull) {
                PhoneSetup.closeQuietly(s);
            }
        }
    }

    // ------------------------------------------------------------------ one request

    private void handle(Socket s) {
        try (Socket sock = s) {
            sock.setSoTimeout(4_000);
            sock.setTcpNoDelay(true);
            BufferedInputStream in = new BufferedInputStream(sock.getInputStream());
            OutputStream out = sock.getOutputStream();
            PhoneSetup.Head head = PhoneSetup.readHead(in);
            if (head == null) return;
            String to = route(head.target, token);
            if (to == null) {
                PhoneSetup.sendText(out, 404, "text/plain; charset=utf-8", Tr.s(R.string.pr_old_code));
            } else if ("GET".equals(head.method) && "/".equals(to)) {
                PhoneSetup.sendText(out, 200, "text/html; charset=utf-8", page());
            } else if ("GET".equals(head.method) && "/field".equals(to)) {
                field(out, onMain(() -> connection() != null));
            } else if ("POST".equals(head.method) && to.startsWith("/k/")) {
                boolean ok = press(to.substring(3));
                PhoneSetup.sendJson(out, ok ? 200 : 400, "{\"ok\":" + ok + "}");
            } else if ("POST".equals(head.method) && "/type".equals(to) && !head.tooLarge && head.contentLen <= 4 * MOST + 16) {
                final String body = new String(PhoneSetup.readBody(in, head.contentLen), StandardCharsets.UTF_8);
                field(out, onMain(() -> type(cut(body), add(body))));
            } else if ("POST".equals(head.method) && "/enter".equals(to)) {
                field(out, onMain(this::enter));
            } else {
                PhoneSetup.sendText(out, 404, "text/plain", "Not found");
            }
        } catch (Throwable gone) { // the phone went away, or its request made no sense
        }
    }

    private static void field(OutputStream out, boolean there) throws Exception {
        PhoneSetup.sendJson(out, 200, "{\"field\":" + there + "}");
    }

    private static boolean onMain(java.util.concurrent.Callable<Boolean> what) throws Exception {
        FutureTask<Boolean> f = new FutureTask<>(what);
        U.MAIN.post(f);
        return f.get(2, TimeUnit.SECONDS);
    }

    private boolean press(String k) {
        if ("home".equals(k)) return HomeButtonService.home();
        int action = global(k), key = media(k);
        if (action != 0) return service.performGlobalAction(action);
        AudioManager am = (AudioManager) service.getSystemService(Context.AUDIO_SERVICE);
        if (key == 0 || am == null) return false;
        switch (key) {
            case KeyEvent.KEYCODE_VOLUME_UP: am.adjustVolume(AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI); break;
            case KeyEvent.KEYCODE_VOLUME_DOWN: am.adjustVolume(AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI); break;
            case KeyEvent.KEYCODE_VOLUME_MUTE: am.adjustVolume(AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI); break;
            default:
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
        }
        return true;
    }

    // ------------------------------------------------------------------ typing (API 33, so by name)

    private Object inputMethod() throws Exception { return AccessibilityService.class.getMethod("getInputMethod").invoke(service); }

    /** The text box the TV's cursor is in, or null. */
    private Object connection() {
        try {
            Object im = inputMethod();
            return im == null ? null : im.getClass().getMethod("getCurrentInputConnection").invoke(im);
        } catch (Throwable none) {
            return null;
        }
    }

    private boolean type(int cut, String add) throws Exception {
        Object to = connection();
        if (to == null) return false;
        java.lang.reflect.Method commit = to.getClass().getMethod("commitText", CharSequence.class, int.class, Class.forName("android.view.inputmethod.TextAttribute"));
        if (cut > 0) {
            // the TV's own keyboard may still hold the word as unfinished, and Android deletes around such a word, never
            // in it (seen on a BRAVIA: "time", two back and "mer" gave "timemer"); adding nothing finishes it
            commit.invoke(to, "", 1, null);
            to.getClass().getMethod("deleteSurroundingText", int.class, int.class).invoke(to, cut, 0);
        }
        if (!add.isEmpty()) commit.invoke(to, add, 1, null);
        return true;
    }

    /** What the box's own Enter does: search, go, next. */
    private boolean enter() throws Exception {
        Object to = connection(), im = inputMethod();
        if (to == null) return false;
        EditorInfo box = (EditorInfo) im.getClass().getMethod("getCurrentInputEditorInfo").invoke(im);
        int does = box == null ? EditorInfo.IME_ACTION_UNSPECIFIED : box.imeOptions & EditorInfo.IME_MASK_ACTION;
        if (does == EditorInfo.IME_ACTION_UNSPECIFIED || does == EditorInfo.IME_ACTION_NONE) {
            for (int a : new int[] {KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP}) {
                to.getClass().getMethod("sendKeyEvent", KeyEvent.class).invoke(to, new KeyEvent(a, KeyEvent.KEYCODE_ENTER));
            }
        } else {
            to.getClass().getMethod("performEditorAction", int.class).invoke(to, does);
        }
        return true;
    }

    // ------------------------------------------------------------------ the page

    private static String button(String k, String name, String path) {
        return "<button type=button data-k=" + k + " aria-label='" + PhoneSetup.escHtml(name) + "'><svg viewBox='0 0 24 24'><path d='" + path + "'/></svg></button>";
    }

    static String page() {
        return "<!doctype html><html><head><meta charset=utf-8>"
                + "<meta name=viewport content='width=device-width,initial-scale=1,viewport-fit=cover,user-scalable=no'>"
                + "<meta name=mobile-web-app-capable content=yes><meta name=apple-mobile-web-app-capable content=yes>"
                + "<meta name=apple-mobile-web-app-status-bar-style content=black-translucent><meta name=theme-color content='#14110e'>"
                + "<title>SuppA TV</title><style>"
                + "*{box-sizing:border-box;-webkit-tap-highlight-color:transparent}"
                + "html,body{margin:0;height:100%;background:#14110e;color:#f4eee6;font:16px -apple-system,BlinkMacSystemFont,system-ui,sans-serif;overscroll-behavior:none}"
                + "body{display:flex;flex-direction:column;gap:clamp(12px,3vh,26px);max-width:420px;margin:0 auto;padding:calc(22px + env(safe-area-inset-top)) 24px calc(22px + env(safe-area-inset-bottom));user-select:none;-webkit-user-select:none}"
                + "button{border:0;padding:0;background:#2a241e;color:inherit;border-radius:18px;height:60px;display:grid;place-items:center;touch-action:none;transition:background .12s ease-out}"
                + "button.on{background:#4a3f33}button:focus-visible,input:focus{outline:2px solid #d9a566;outline-offset:2px}"
                + "svg{width:26px;height:26px;fill:none;stroke:currentColor;stroke-width:1.9;stroke-linecap:round;stroke-linejoin:round}"
                + ".row{display:grid;grid-template-columns:repeat(3,1fr);gap:12px}.row.two{grid-template-columns:1fr 1fr}"
                + ".pad{position:relative;flex:none;width:min(100%,300px,36vh);aspect-ratio:1;margin:auto;border-radius:50%;background:#2a241e;overflow:hidden}"
                + ".pad button{position:absolute;background:none;border-radius:0;width:34%;height:34%}"
                + ".pad button.on{color:#d9a566;background:none}"
                + "[data-k=up]{top:0;left:33%}[data-k=down]{bottom:0;left:33%}[data-k=left]{left:0;top:33%}[data-k=right]{right:0;top:33%}"
                + ".pad [data-k=ok]{left:31%;top:31%;width:38%;height:38%;border-radius:50%;background:#14110e;font-weight:600;font-size:19px}"
                + ".pad [data-k=ok].on{background:#d9a566;color:#14110e}"
                + ".type{display:grid;grid-template-columns:1fr 60px 60px;gap:12px}"
                + "input{min-width:0;height:60px;border:1px solid #6b5c4a;border-radius:18px;background:none;color:inherit;font-size:17px;padding:0 16px;user-select:text;-webkit-user-select:text}"
                + "input::placeholder{color:#b5a692}#say{min-height:20px;margin:calc(8px - clamp(12px,3vh,26px)) 0 0;font-size:14px;color:#d9c3a5;text-align:center}"
                + "@media(prefers-reduced-motion:reduce){button{transition:none}}"
                + "</style></head><body>"
                + "<div class=pad>"
                + button("up", Tr.s(R.string.pr_up), "M6 15l6-6 6 6") + button("left", Tr.s(R.string.pr_left), "M15 6l-6 6 6 6")
                + "<button type=button data-k=ok >" + PhoneSetup.escHtml(Tr.s(R.string.ok)) + "</button>"
                + button("right", Tr.s(R.string.pr_right), "M9 6l6 6-6 6") + button("down", Tr.s(R.string.pr_down), "M6 9l6 6 6-6")
                + "</div>"
                + "<div class='row two'>"
                + button("back", Tr.s(R.string.pr_back), "M9 7l-5 5 5 5M4 12h11a5 5 0 0 1 0 10h-2") + button("home", Tr.s(R.string.pr_home), "M4 11l8-7 8 7v9h-5v-6H9v6H4z")
                + "</div><div class=row>"
                + button("rew", Tr.s(R.string.pr_rew), "M11 6l-7 6 7 6zM20 6l-7 6 7 6z") + button("play", Tr.s(R.string.pr_play), "M4 6l8 6-8 6zM16 6v12M20 6v12")
                + button("fwd", Tr.s(R.string.pr_fwd), "M13 6l7 6-7 6zM4 6l7 6-7 6z")
                + "</div><div class=row>"
                + button("voldown", Tr.s(R.string.pr_voldown), "M4 9v6h4l5 4V5L8 9zM16 12h5") + button("mute", Tr.s(R.string.pr_mute), "M4 9v6h4l5 4V5L8 9zM16 9l5 6M21 9l-5 6")
                + button("volup", Tr.s(R.string.pr_volup), "M4 9v6h4l5 4V5L8 9zM16 12h5M18.5 9.5v5")
                + "</div><div class=type>"
                + "<input id=t type=text autocomplete=off autocapitalize=none spellcheck=false enterkeyhint=go placeholder='" + PhoneSetup.escHtml(Tr.s(R.string.pr_type)) + "'>"
                + "<button type=button id=del aria-label='" + PhoneSetup.escHtml(Tr.s(R.string.kl_delete)) + "'><svg viewBox='0 0 24 24'><path d='M9 5h11v14H9l-6-7zM12 9.5l5 5M17 9.5l-5 5'/></svg></button>"
                + "<button type=button id=go aria-label='" + PhoneSetup.escHtml(Tr.s(R.string.done)) + "'><svg viewBox='0 0 24 24'><path d='M20 5v8H5M9 9l-4 4 4 4'/></svg></button>"
                + "</div><p id=say role=status></p><script>"
                + "var B=location.pathname.replace(/\\/$/,''),T={none:" + PhoneSetup.js(Tr.s(R.string.pr_no_box)) + ",gone:" + PhoneSetup.js(Tr.s(R.string.pr_gone)) + "},"
                + "say=document.getElementById('say'),t=document.getElementById('t'),busy=0,q=Promise.resolve(),was='';"
                // one after the other, so the presses arrive in the order you made them
                + "function send(p,b){busy++;q=q.then(function(){return fetch(B+p,{method:p=='/field'?'GET':'POST',body:b,signal:AbortSignal.timeout?AbortSignal.timeout(4000):undefined})})"
                + ".then(function(r){return r.json()}).then(function(d){busy--;say.textContent=d.field===false?T.none:'';return d},function(){busy--;say.textContent=T.gone;return {}});return q}"
                + "function hold(b,f){var w;function off(){clearTimeout(w);b.classList.remove('on')}"
                + "b.addEventListener('pointerdown',function(e){e.preventDefault();b.classList.add('on');if(navigator.vibrate)navigator.vibrate(8);f();"
                + "if(/^(up|down|left|right|volup|voldown)$/.test(b.dataset.k)||b.id=='del')w=setTimeout(function again(){if(!busy)f();w=setTimeout(again,140)},420)});"
                + "['pointerup','pointercancel','pointerleave'].forEach(function(n){b.addEventListener(n,off)});"
                + "b.addEventListener('click',function(e){if(e.detail===0)f()})}" // a keyboard or a screen reader
                + "document.querySelectorAll('[data-k]').forEach(function(b){hold(b,function(){send('/k/'+b.dataset.k)})});"
                // only what changed goes to the TV: so many letters back, these added
                + "function typed(){var n=t.value,i=0;while(i<n.length&&i<was.length&&n[i]==was[i])i++;var c=was.length-i,a=n.slice(i);was=n;if(c||a)send('/type',c+'\\n'+a)}"
                + "function fresh(){t.value=was=''}"
                + "t.addEventListener('input',typed);t.addEventListener('focus',function(){fresh();send('/field')});"
                + "function go(){send('/enter');fresh();t.blur()}"
                + "t.addEventListener('keydown',function(e){if(e.key=='Enter'){e.preventDefault();go()}});"
                + "hold(document.getElementById('del'),function(){if(t.value){t.value=t.value.slice(0,-1);typed()}else send('/type','1\\n')});"
                + "document.getElementById('go').addEventListener('click',go);"
                + "</script></body></html>";
    }
}
