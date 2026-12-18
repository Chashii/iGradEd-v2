
(function () {
    "use strict";

    var root = document.documentElement;
    var THEME_KEY = "igraded.theme";
    var ACCENT_KEY = "igraded.accent";

    function read(key) {
        try { return localStorage.getItem(key); } catch (e) { return null; }
    }
    function write(key, value) {
        try {
            if (value === null) localStorage.removeItem(key);
            else localStorage.setItem(key, value);
        } catch (e) {}
    }

    var theme = read(THEME_KEY) === "dark" ? "dark" : "light";
    root.setAttribute("data-theme", theme);

    function isHex(v) { return typeof v === "string" && /^#[0-9a-fA-F]{6}$/.test(v); }

    function hexToRgb(hex) {
        return [parseInt(hex.substr(1, 2), 16), parseInt(hex.substr(3, 2), 16), parseInt(hex.substr(5, 2), 16)];
    }

    function rgbToHex(rgb) {
        return "#" + rgb.map(function (n) {
            var h = Math.max(0, Math.min(255, Math.round(n))).toString(16);
            return h.length < 2 ? "0" + h : h;
        }).join("");
    }

    function rgbToHsl(rgb) {
        var r = rgb[0] / 255, g = rgb[1] / 255, b = rgb[2] / 255;
        var max = Math.max(r, g, b), min = Math.min(r, g, b);
        var h = 0, s = 0, l = (max + min) / 2;
        if (max !== min) {
            var d = max - min;
            s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
            if (max === r) h = (g - b) / d + (g < b ? 6 : 0);
            else if (max === g) h = (b - r) / d + 2;
            else h = (r - g) / d + 4;
            h *= 60;
        }
        return [h, s * 100, l * 100];
    }

    function hslToHex(h, s, l) {
        s /= 100; l /= 100;
        var c = (1 - Math.abs(2 * l - 1)) * s;
        var x = c * (1 - Math.abs((h / 60) % 2 - 1));
        var m = l - c / 2;
        var r = 0, g = 0, b = 0;
        if (h < 60) { r = c; g = x; }
        else if (h < 120) { r = x; g = c; }
        else if (h < 180) { g = c; b = x; }
        else if (h < 240) { g = x; b = c; }
        else if (h < 300) { r = x; b = c; }
        else { r = c; b = x; }
        return rgbToHex([(r + m) * 255, (g + m) * 255, (b + m) * 255]);
    }

    function luminance(hex) {
        var c = hexToRgb(hex).map(function (v) {
            v /= 255;
            return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
        });
        return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
    }

    function contrast(a, b) {
        var la = luminance(a), lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    function readableOn(h, s, l, pageHex, lighten) {
        var hex = hslToHex(h, s, l);
        var guard = 0;
        while (contrast(hex, pageHex) < 4.5 && guard < 80) {
            l += lighten ? 1 : -1;
            l = Math.max(4, Math.min(96, l));
            hex = hslToHex(h, s, l);
            guard++;
        }
        return hex;
    }

    var VARS = ["--brand", "--brand-strong", "--brand-soft", "--on-brand",
                "--side", "--side-ink", "--side-brand", "--slide-a", "--slide-b"];

    function clearAccent() {
        for (var i = 0; i < VARS.length; i++) root.style.removeProperty(VARS[i]);
    }

    function applyAccent() {
        var hex = read(ACCENT_KEY);
        if (!isHex(hex)) { clearAccent(); return; }

        var dark = root.getAttribute("data-theme") === "dark";
        var hsl = rgbToHsl(hexToRgb(hex));
        var h = hsl[0];
        var s = Math.max(35, Math.min(85, hsl[1]));

        var page = dark ? "#16201b" : "#ffffff";
        var brand = readableOn(h, s, Math.max(30, Math.min(70, hsl[2])), page, dark);
        var onBrand = contrast("#ffffff", brand) >= contrast("#0b1410", brand) ? "#ffffff" : "#0b1410";
        var rgb = hexToRgb(brand);

        var set = function (name, value) { root.style.setProperty(name, value); };
        set("--brand", brand);
        set("--brand-strong", brand);
        set("--brand-soft", dark ? "rgba(" + rgb.join(",") + ",.16)" : hslToHex(h, Math.min(s, 45), 91));
        set("--on-brand", onBrand);
        set("--side", dark ? hslToHex(h, 30, 6) : hslToHex(h, 45, 15));
        set("--side-ink", dark ? hslToHex(h, 12, 68) : hslToHex(h, 20, 82));
        set("--side-brand", hslToHex(h, 60, 66));
        // The banner always has white text, so its colours must be dark enough for white
        var slideA = readableOn(h, s, 27, "#ffffff", false);
        var slideL = rgbToHsl(hexToRgb(slideA))[2];
        set("--slide-a", slideA);
        set("--slide-b", hslToHex(h, s, Math.max(6, slideL - 10)));
    }

    applyAccent();

    if (window.MutationObserver) {
        new MutationObserver(applyAccent).observe(root, { attributes: true, attributeFilter: ["data-theme"] });
    }

    window.IGTheme = {
        getAccent: function () { var v = read(ACCENT_KEY); return isHex(v) ? v.toLowerCase() : null; },
        setAccent: function (hex) {
            write(ACCENT_KEY, isHex(hex) ? hex.toLowerCase() : null);
            applyAccent();
        }
    };
})();
