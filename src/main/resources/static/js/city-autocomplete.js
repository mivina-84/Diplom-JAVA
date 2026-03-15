/**
 * Автодополнение поля «Город»: подсказки запрашиваются с нашего API (сервер подгружает JSON russia-cities, без CORS).
 * Используется на главной, в формах создания и редактирования отеля.
 */
(function () {
    'use strict';

    var AUTOCOMPLETE_URL = '/api/cities/autocomplete';
    var DEBOUNCE_MS = 200;

    var debounceTimer = null;

    /**
     * Запрашивает подсказки городов с бэкенда.
     * @param {string} query — строка поиска (может быть пустой, тогда вернутся первые города).
     * @returns {Promise<Array<{city: string}>>}
     */
    function fetchSuggestions(query) {
        var url = AUTOCOMPLETE_URL + '?q=' + encodeURIComponent(query || '');
        return fetch(url)
            .then(function (r) {
                if (!r.ok) throw new Error('HTTP ' + r.status);
                return r.json();
            })
            .then(function (data) {
                return Array.isArray(data) ? data : [];
            })
            .catch(function (err) {
                console.warn('City autocomplete request failed:', err);
                return [];
            });
    }

    /**
     * Создаёт DOM-элемент выпадающего списка подсказок.
     * @param {HTMLInputElement} input
     * @returns {HTMLDivElement}
     */
    function createDropdown(input) {
        var wrap = document.createElement('div');
        wrap.className = 'city-suggestions';
        wrap.setAttribute('role', 'listbox');
        wrap.setAttribute('aria-hidden', 'true');
        wrap.style.display = 'none';
        input.parentNode.appendChild(wrap);
        return wrap;
    }

    /**
     * Показывает подсказки в выпадающем списке. Каждый элемент — объект с полем city.
     * @param {HTMLDivElement} dropdown
     * @param {Array<{city: string}>} suggestions
     * @param {HTMLInputElement} input
     */
    var ALL_DESTINATIONS_LABEL = 'Все направления';

    function showSuggestions(dropdown, suggestions, input) {
        dropdown.innerHTML = '';
        dropdown.setAttribute('aria-hidden', 'false');
        dropdown.style.display = 'block';

        if (input.dataset.allowAllDestinations === 'true') {
            var allEl = document.createElement('div');
            allEl.className = 'city-suggestion-item city-suggestion-item--all';
            allEl.setAttribute('role', 'option');
            allEl.textContent = ALL_DESTINATIONS_LABEL;
            allEl.addEventListener('mousedown', function (e) {
                e.preventDefault();
                input.value = ALL_DESTINATIONS_LABEL;
                hideDropdown(dropdown);
                input.focus();
            });
            dropdown.appendChild(allEl);
        }

        suggestions.forEach(function (item) {
            var name = item && item.city;
            if (!name) return;
            var el = document.createElement('div');
            el.className = 'city-suggestion-item';
            el.setAttribute('role', 'option');
            el.textContent = name;
            el.addEventListener('mousedown', function (e) {
                e.preventDefault();
                input.value = name;
                hideDropdown(dropdown);
                input.focus();
            });
            dropdown.appendChild(el);
        });
    }

    function hideDropdown(dropdown) {
        dropdown.style.display = 'none';
        dropdown.setAttribute('aria-hidden', 'true');
        dropdown.innerHTML = '';
    }

    /**
     * Инициализирует автодополнение для поля с id="city".
     */
    function init() {
        var input = document.getElementById('city');
        if (!input || input.dataset.cityAutocomplete === 'true') return;
        input.dataset.cityAutocomplete = 'true';

        var dropdown = createDropdown(input);

        function onInput(isFocus) {
            clearTimeout(debounceTimer);
            var value = (input.value || '').trim();
            var isEmpty = value === '';
            var showImmediately = isFocus && isEmpty && input.dataset.allowAllDestinations === 'true';
            if (showImmediately) {
                showSuggestions(dropdown, [], input);
            }
            var delay = isEmpty ? 0 : DEBOUNCE_MS;
            debounceTimer = setTimeout(function () {
                fetchSuggestions(value).then(function (list) {
                    showSuggestions(dropdown, list, input);
                });
            }, delay);
        }

        function onBlur() {
            setTimeout(function () { hideDropdown(dropdown); }, 200);
        }

        input.addEventListener('input', function () { onInput(false); });
        input.addEventListener('focus', function () { onInput(true); });
        input.addEventListener('blur', onBlur);
        input.addEventListener('keydown', function (e) {
            if (e.key === 'Escape') hideDropdown(dropdown);
        });
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init);
    } else {
        init();
    }
})();
