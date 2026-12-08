<%-- 
    Document   : header
    Created on : Mar 15, 2026, 6:37:13 PM
    Author     : myniy
--%>

<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<header class="top-header">
    <div class="greeting">
        <h1><c:out value="${param.title}"/></h1>
        <p><c:out value="${param.subtitle}"/></p>
    </div>

    <div class="header-actions">
        <label class="theme-switch" for="checkbox" title="Đổi giao diện">
            <input type="checkbox" id="checkbox" />
            <div class="slider">
                <i class="fa-solid fa-moon"></i>
                <i class="fa-solid fa-sun"></i>
            </div>
        </label>
    </div>
</header>

<script>
    const toggleSwitch = document.querySelector('.theme-switch input[type="checkbox"]');

    function syncTheme() {
        const currentTheme = localStorage.getItem('theme');
        if (currentTheme === 'dark') {
            document.documentElement.setAttribute('data-theme', 'dark');
            if (toggleSwitch)
                toggleSwitch.checked = true;
        } else {
            document.documentElement.removeAttribute('data-theme');
            if (toggleSwitch)
                toggleSwitch.checked = false;
        }
    }

    syncTheme();

    window.addEventListener('pageshow', function (event) {
        syncTheme();
    });

    if (toggleSwitch) {
        toggleSwitch.addEventListener('change', function (e) {
            if (e.target.checked) {
                document.documentElement.setAttribute('data-theme', 'dark');
                localStorage.setItem('theme', 'dark');
            } else {
                document.documentElement.removeAttribute('data-theme');
                localStorage.setItem('theme', 'light');
            }
        });
    }

    document.addEventListener('input', function (e) {
        if (e.target && e.target.classList.contains('auto-format-plate')) {
            const val = e.target.value.toUpperCase();
            const clean = val.replace(/[^A-Z0-9]/g, '');
            let formatted = val;
            if (clean.length >= 7) {
                const tail5 = clean.slice(-5);
                const tail4 = clean.slice(-4);
                if (/^\d{5}$/.test(tail5)) {
                    formatted = clean.slice(0, -5) + '-' + tail5.slice(0, 3) + '.' + tail5.slice(3);
                } else if (/^\d{4}$/.test(tail4)) {
                    formatted = clean.slice(0, -4) + '-' + tail4;
                }
            }
            if (e.target.value !== formatted) {
                e.target.value = formatted;
            }
        }
    }, true);
</script>
