(function () {
    "use strict";

    var SIDEBAR_KEY = "igraded.sidebar";
    var mobileQuery = window.matchMedia("(max-width: 899px)");

    var body = document.body;
    var toggle = document.getElementById("sidebar-toggle");
    var backdrop = document.getElementById("backdrop");
    var sidebar = document.getElementById("sidebar");

    var THEME_KEY = "igraded.theme";
    var root = document.documentElement;
    var themeBtn = document.getElementById("theme-toggle");

    function setTheme(theme, remember) {
        root.setAttribute("data-theme", theme);
        if (themeBtn) themeBtn.setAttribute("aria-checked", String(theme === "dark"));
        if (remember) {
            try { localStorage.setItem(THEME_KEY, theme); } catch (e) { /* ignore */ }
        }
    }

    if (themeBtn) {
        setTheme(root.getAttribute("data-theme") === "dark" ? "dark" : "light", false);
        themeBtn.addEventListener("click", function () {
            setTheme(root.getAttribute("data-theme") === "dark" ? "light" : "dark", true);
        });
    }

    var tabLinks = document.querySelectorAll(".tabbar__link");
    for (var t = 0; t < tabLinks.length; t++) {
        var path = (tabLinks[t].getAttribute("href") || "").split("?")[0];
        if (!path) continue;
        var here = location.pathname;
        var on = tabLinks[t].getAttribute("data-match") === "exact" ? here === path : (here === path || here.indexOf(path + "/") === 0);
        if (on) { tabLinks[t].classList.add("is-active"); tabLinks[t].setAttribute("aria-current", "page"); }
    }

    var customizeBtn = document.getElementById("customize-toggle");
    var customizePanel = document.getElementById("customize-panel");

    if (customizeBtn && customizePanel && window.IGTheme) {
        var swatches = customizePanel.querySelectorAll(".swatch");
        var custom = document.getElementById("accent-custom");
        var DEFAULT_ACCENT = "#0e6b5b";

        var markSelected = function () {
            var current = window.IGTheme.getAccent() || DEFAULT_ACCENT;
            for (var i = 0; i < swatches.length; i++) {
                swatches[i].setAttribute("aria-pressed", String(swatches[i].getAttribute("data-color") === current));
            }
            if (custom) custom.value = current;
        };

        for (var n = 0; n < swatches.length; n++) {
            swatches[n].style.setProperty("--sw", swatches[n].getAttribute("data-color"));
            swatches[n].addEventListener("click", function (e) {
                var color = e.currentTarget.getAttribute("data-color");
                window.IGTheme.setAccent(color === DEFAULT_ACCENT ? null : color);
                markSelected();
            });
        }

        if (custom) {
            custom.addEventListener("input", function () {
                window.IGTheme.setAccent(custom.value === DEFAULT_ACCENT ? null : custom.value);
                markSelected();
            });
        }

        document.getElementById("accent-reset").addEventListener("click", function () {
            window.IGTheme.setAccent(null);
            markSelected();
        });

        customizeBtn.addEventListener("click", function () {
            var open = customizePanel.hidden;
            customizePanel.hidden = !open;
            customizeBtn.setAttribute("aria-expanded", String(open));
        });

        markSelected();
    }

    function isClosed() {
        return body.classList.contains("sidebar-closed");
    }

    function setSidebar(open, remember) {
        body.classList.toggle("sidebar-closed", !open);
        if (toggle) toggle.setAttribute("aria-expanded", String(open));
        if (backdrop) backdrop.hidden = !(open && mobileQuery.matches);

        if (remember && !mobileQuery.matches) {
            try { localStorage.setItem(SIDEBAR_KEY, open ? "open" : "closed"); } catch (e) { /* ignore */ }
        }
    }

    function initialSidebarState() {
        if (mobileQuery.matches) return false;
        try { return localStorage.getItem(SIDEBAR_KEY) !== "closed"; } catch (e) { return true; }
    }

    if (sidebar && toggle) {
        setSidebar(initialSidebarState(), false);

        toggle.addEventListener("click", function () {
            setSidebar(isClosed(), true);
        });

        if (backdrop) {
            backdrop.addEventListener("click", function () { setSidebar(false, false); });
        }

        document.addEventListener("keydown", function (e) {
            if (e.key === "Escape" && mobileQuery.matches && !isClosed()) {
                setSidebar(false, false);
                toggle.focus();
            }
        });

        var onBreakpoint = function () { setSidebar(initialSidebarState(), false); };
        if (mobileQuery.addEventListener) mobileQuery.addEventListener("change", onBreakpoint);
        else if (mobileQuery.addListener) mobileQuery.addListener(onBreakpoint);

        // Tapping a link inside the phone drawer closes it
        sidebar.addEventListener("click", function (e) {
            if (mobileQuery.matches && e.target.closest("a")) setSidebar(false, false);
        });
    }

    var todoList = document.getElementById("todo-list");

    if (todoList) {
        var addBtn = document.getElementById("todo-add");
        var form = document.getElementById("todo-form");
        var input = document.getElementById("todo-input");
        var summary = document.getElementById("todo-summary");

        function updateSummary() {
            var items = todoList.querySelectorAll(".todo__item");
            var open = 0;
            for (var n = 0; n < items.length; n++) {
                if (!items[n].classList.contains("is-done")) open++;
            }
            if (items.length === 0) summary.textContent = "No tasks yet";
            else if (open === 0) summary.textContent = "All caught up";
            else summary.textContent = open + (open === 1 ? " task to do" : " tasks to do");
        }

        function csrfValue(name) {
            var el = document.querySelector("#todo-form input[name=_csrf]");
            return el ? el.value : "";
        }

        todoList.addEventListener("change", function (e) {
            var li = e.target.closest(".todo__item");
            if (!li || e.target.type !== "checkbox") return;
            var box = e.target;
            var wanted = box.checked;
            li.classList.toggle("is-done", wanted);
            updateSummary();

            var data = new URLSearchParams();
            data.set("done", String(wanted));
            fetch("/todos/" + encodeURIComponent(li.getAttribute("data-id")) + "/done", {
                method: "POST",
                headers: { "X-CSRF-TOKEN": csrfValue() },
                body: data
            }).then(function (res) {
                if (!res.ok) throw new Error("failed");
            }).catch(function () {
                box.checked = !wanted;
                li.classList.toggle("is-done", !wanted);
                updateSummary();
                alert("Could not save that change. Please try again.");
            });
        });

        if (addBtn) {
            addBtn.addEventListener("click", function () {
                var show = form.hidden;
                form.hidden = !show;
                addBtn.setAttribute("aria-expanded", String(show));
                if (show) input.focus();
            });
        }
    }

    var typeRadios = document.querySelectorAll("input[name=accountType]");
    var studentFields = document.getElementById("signup-student");
    var teacherFields = document.getElementById("signup-teacher");

    if (typeRadios.length && studentFields && teacherFields) {
        var syncType = function () {
            var student = document.querySelector("input[name=accountType]:checked");
            var isStudent = !student || student.value === "STUDENT";
            studentFields.hidden = !isStudent;
            teacherFields.hidden = isStudent;
        };
        for (var r = 0; r < typeRadios.length; r++) {
            typeRadios[r].addEventListener("change", syncType);
        }
        syncType();
    }

    var bell = document.getElementById("notify-btn");
    var badge = document.getElementById("notify-badge");
    var notifyPanel = document.getElementById("notify-panel");

    if (bell && badge && notifyPanel) {
        var csrfMeta = document.querySelector("meta[name=_csrf]");
        var csrfToken = csrfMeta ? csrfMeta.getAttribute("content") || "" : "";

        var showCount = function (n) {
            n = Number(n) || 0;
            badge.hidden = n < 1;
            badge.textContent = n > 9 ? "9+" : String(n);
            bell.setAttribute("aria-label", n > 0 ? "Notifications, " + n + " unread" : "Notifications");
        };

        var refreshCount = function () {
            if (document.hidden) return;
            fetch(bell.getAttribute("data-count-url"), { credentials: "same-origin", headers: { "Accept": "application/json" } })
                .then(function (res) { return res.ok ? res.json() : null; })
                .then(function (data) { if (data) showCount(data.unread); })
                .catch(function () {});
        };

        var closePanel = function (giveFocusBack) {
            notifyPanel.hidden = true;
            bell.setAttribute("aria-expanded", "false");
            if (giveFocusBack) bell.focus();
        };

        var openPanel = function () {
            fetch(bell.getAttribute("data-panel-url"), { credentials: "same-origin" })
                .then(function (res) {
                    if (!res.ok || res.redirected) throw new Error("failed");
                    return res.text();
                })
                .then(function (html) {
                    notifyPanel.innerHTML = html;
                    notifyPanel.hidden = false;
                    bell.setAttribute("aria-expanded", "true");

                    var marker = notifyPanel.querySelector("[data-asof]");
                    if (!marker) return;
                    var data = new URLSearchParams();
                    data.set("asOf", marker.getAttribute("data-asof"));
                    fetch(bell.getAttribute("data-seen-url"), {
                        method: "POST",
                        credentials: "same-origin",
                        headers: { "X-CSRF-TOKEN": csrfToken },
                        body: data
                    }).then(function (res) { if (res.ok) showCount(0); }).catch(function () { });
                })
                .catch(function () {
                    window.location.href = bell.href;
                });
        };

        bell.addEventListener("click", function (e) {
            if (e.ctrlKey || e.metaKey || e.shiftKey || e.button !== 0) return;
            e.preventDefault();
            if (notifyPanel.hidden) openPanel(); else closePanel(false);
        });

        document.addEventListener("click", function (e) {
            if (!notifyPanel.hidden && !e.target.closest("#notify")) closePanel(false);
        });

        document.addEventListener("keydown", function (e) {
            if (e.key === "Escape" && !notifyPanel.hidden) closePanel(true);
        });

        refreshCount();
        setInterval(refreshCount, 60000);
    }

    var qrBox = document.getElementById("qr-box");
    var qrImg = document.getElementById("qr-img");
    var rosterBox = document.getElementById("roster");

    var qrLeft = document.getElementById("qr-left");
    var qrBar = document.getElementById("qr-bar");
    if (qrLeft && qrBar) {
        var tick = function () {
            var left = 20 - (Math.floor(Date.now() / 1000) % 20);
            qrLeft.textContent = "New code in " + left + " s";
            qrBar.style.width = (left / 20 * 100) + "%";
        };
        tick();
        setInterval(tick, 1000);
    }

    if (qrBox && qrImg) {
        setInterval(function () {
            if (!document.hidden) {
                qrImg.src = qrBox.getAttribute("data-src") + "?_=" + Date.now();
            }
        }, 10000);
    }

    if (rosterBox) {
        setInterval(function () {
            if (document.hidden || rosterBox.getAttribute("data-open") !== "true") return;
            if (rosterBox.contains(document.activeElement) && document.activeElement !== document.body) return;
            fetch(rosterBox.getAttribute("data-url"), { credentials: "same-origin" })
                .then(function (res) { return res.ok ? res.text() : null; })
                .then(function (html) {
                    if (!html) return;
                    var tmp = document.createElement("div");
                    tmp.innerHTML = html;
                    var fresh = tmp.firstElementChild;
                    if (fresh && fresh.id === "roster") {
                        rosterBox.innerHTML = fresh.innerHTML;
                        var src = rosterBox.querySelector("[data-totals]");
                        var totals = document.getElementById("totals");
                        if (src && totals) {
                            totals.innerHTML = src.innerHTML;
                        }
                    }
                })
                .catch(function () {});
        }, 5000);
    }

    var uploadForm = document.getElementById("upload-form");

    if (uploadForm) {
        var fileInput = document.getElementById("files");
        var uploadBtn = document.getElementById("upload-btn");
        var maxFile = Number(uploadForm.getAttribute("data-max"));
        var remaining = Number(uploadForm.getAttribute("data-remaining"));

        function sizeLabel(bytes) {
            if (bytes < 1024) return bytes + " B";
            var units = ["KB", "MB", "GB"];
            var v = bytes, u = -1;
            do { v /= 1024; u++; } while (v >= 1024 && u < units.length - 1);
            return (v >= 100 || v === Math.round(v) ? Math.round(v) : v.toFixed(1)) + " " + units[u];
        }

        uploadForm.addEventListener("submit", function (e) {
            var chosen = fileInput.files;
            var total = 0;
            for (var i = 0; i < chosen.length; i++) {
                if (maxFile && chosen[i].size > maxFile) {
                    e.preventDefault();
                    alert(chosen[i].name + " is larger than " + sizeLabel(maxFile) + ".");
                    return;
                }
                total += chosen[i].size;
            }
            if (total > remaining) {
                e.preventDefault();
                alert("These files need " + sizeLabel(total) + " but you only have " + sizeLabel(remaining) + " left.");
                return;
            }
            uploadBtn.disabled = true;
            uploadBtn.textContent = "Uploading...";
        });

        window.addEventListener("pageshow", function () {
            uploadBtn.disabled = false;
            uploadBtn.textContent = "Upload";
        });
    }

    (function () {
        var tabs = document.querySelector(".roster__tabs");
        var roster = document.querySelector(".roster");
        if (!tabs || !roster) return;
        var groups = roster.querySelectorAll(".roster__grp");
        if (groups.length < 2) return;
        roster.classList.add("has-tabs");
        var show = function (idx) {
            for (var i = 0; i < groups.length; i++) {
                groups[i].classList.toggle("on", groups[i].getAttribute("data-group") === idx);
            }
            var btns = tabs.querySelectorAll("button");
            for (var j = 0; j < btns.length; j++) {
                var on = btns[j].getAttribute("data-group") === idx;
                btns[j].classList.toggle("on", on);
                btns[j].setAttribute("aria-selected", on ? "true" : "false");
            }
        };
        tabs.addEventListener("click", function (e) {
            var b = e.target.closest("button[data-group]");
            if (b) show(b.getAttribute("data-group"));
        });
        show("0");
    })();

    var track = document.getElementById("banner-track");
    if (!track) return;

    var slides = track.children;
    var dots = document.querySelectorAll("#banner-dots .dot");
    var prev = document.getElementById("banner-prev");
    var next = document.getElementById("banner-next");
    var pauseBtn = document.getElementById("banner-pause");
    var countEl = document.getElementById("banner-count");
    var banner = document.getElementById("banner");
    var count = slides.length;
    var index = 0;
    var timer = null;
    var paused = false;
    var AUTOPLAY_MS = 6000;
    var reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

    function show(i) {
        index = (i + count) % count;
        track.style.transform = "translateX(" + (-100 * index) + "%)";
        for (var s = 0; s < count; s++) {
            slides[s].setAttribute("aria-hidden", String(s !== index));
        }
        for (var d = 0; d < dots.length; d++) {
            dots[d].setAttribute("aria-selected", String(d === index));
        }
        if (countEl) countEl.textContent = (index + 1) + " of " + count;
    }

    function stop() {
        if (timer) { clearInterval(timer); timer = null; }
    }

    function start() {
        if (reduceMotion || paused || count < 2) return;
        stop();
        timer = setInterval(function () { show(index + 1); }, AUTOPLAY_MS);
    }

    function go(i) { show(i); start(); }

    if (prev) prev.addEventListener("click", function () { go(index - 1); });
    if (next) next.addEventListener("click", function () { go(index + 1); });
    for (var d = 0; d < dots.length; d++) {
        (function (n) { dots[n].addEventListener("click", function () { go(n); }); })(d);
    }

    if (pauseBtn) {
        pauseBtn.addEventListener("click", function () {
            paused = !paused;
            pauseBtn.setAttribute("aria-pressed", String(paused));
            pauseBtn.setAttribute("aria-label", paused ? "Play slideshow" : "Pause slideshow");
            if (paused) stop(); else start();
        });
    }

    banner.addEventListener("mouseenter", stop);
    banner.addEventListener("mouseleave", start);
    banner.addEventListener("focusin", stop);
    banner.addEventListener("focusout", start);

    var startX = null;
    banner.addEventListener("touchstart", function (e) {
        startX = e.touches[0].clientX;
        stop();
    }, { passive: true });
    banner.addEventListener("touchend", function (e) {
        if (startX !== null) {
            var dx = e.changedTouches[0].clientX - startX;
            if (Math.abs(dx) > 40) show(index + (dx < 0 ? 1 : -1));
            startX = null;
        }
        start();
    }, { passive: true });

    document.addEventListener("visibilitychange", function () {
        if (document.hidden) stop(); else start();
    });

    show(0);
    start();

})();
