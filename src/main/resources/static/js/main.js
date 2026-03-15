

(function() {
    'use strict';

    async function safeFetch(url, options = {}) {
        try {
            const controller = new AbortController();
            const timeoutId = setTimeout(() => controller.abort(), 30000); // 30 second timeout
            
            const response = await fetch(url, {
                ...options,
                signal: controller.signal
            });
            
            clearTimeout(timeoutId);
            
            if (!response.ok) {
                throw new Error(`HTTP error! status: ${response.status}`);
            }
            
            return response;
        } catch (error) {
            if (error.name === 'AbortError' || 
                error.message.includes('ERR_NETWORK_IO_SUSPENDED') ||
                error.message.includes('kaspersky') ||
                error.message.includes('Failed to fetch')) {
                console.warn('Network request interrupted (possibly by browser extension):', error.message);
                return null;
            }
            
            console.error('Fetch error:', error);
            throw error;
        }
    }

    async function safeFetchJson(url, options = {}) {
        const response = await safeFetch(url, options);
        if (!response) return null;
        
        try {
            return await response.json();
        } catch (error) {
            console.error('JSON parse error:', error);
            return null;
        }
    }

    function initSearchForm() {
        const checkInInput = document.getElementById('checkInDate') || document.getElementById('checkIn');
        const checkOutInput = document.getElementById('checkOutDate') || document.getElementById('checkOut');
        const adultsInput = document.getElementById('adults');
        const childrenInput = document.getElementById('children');
        const searchForm = document.getElementById('searchForm');
        
        if (searchForm) {
            searchForm.addEventListener('submit', function(e) {
                const params = {
                    city: document.getElementById('city')?.value || '',
                    checkIn: checkInInput?.value || '',
                    checkOut: checkOutInput?.value || '',
                    guests: document.getElementById('guests')?.value || ''
                };

                console.log('Form submitting with parameters:', params);

                // Сохраняем последние параметры поиска в cookie
                try {
                    const encoded = encodeURIComponent(JSON.stringify(params));
                    document.cookie = `lastSearch=${encoded};path=/;max-age=${60 * 60 * 24 * 7}`; // 7 дней
                } catch (err) {
                    console.warn('Unable to save search params to cookies:', err);
                }
            });
        }
        
        if (!checkInInput || !checkOutInput) return;
        
        const today = new Date().toISOString().split('T')[0];
        checkInInput.setAttribute('min', today);
        checkOutInput.setAttribute('min', today);
        
        checkInInput.addEventListener('change', function() {
            if (this.value) {
                const checkInDate = new Date(this.value);
                checkInDate.setDate(checkInDate.getDate() + 1);
                checkOutInput.setAttribute('min', checkInDate.toISOString().split('T')[0]);
                
                if (checkOutInput.value && new Date(checkOutInput.value) <= new Date(this.value)) {
                    checkOutInput.value = '';
                }
            }
        });
        
        checkOutInput.addEventListener('change', function() {
            if (checkInInput.value && this.value) {
                if (new Date(this.value) <= new Date(checkInInput.value)) {
                    alert('Дата выезда должна быть после даты заезда');
                    this.value = '';
                }
            }
        });
        
        adultsInput?.addEventListener('change', function() {
            if (parseInt(this.value) < 1) {
                this.value = 1;
            }
            if (parseInt(this.value) > 10) {
                this.value = 10;
            }
        });
        
        childrenInput?.addEventListener('change', function() {
            if (parseInt(this.value) < 0) {
                this.value = 0;
            }
            if (parseInt(this.value) > 10) {
                this.value = 10;
            }
        });
    }

    let autocompleteTimeout;
    function initCityAutocomplete() {
        const cityInput = document.getElementById('city');
        const autocompleteDropdown = document.getElementById('autocompleteDropdown');
        
        if (!cityInput || !autocompleteDropdown) return;
        
        let selectedIndex = -1;
        let currentSuggestions = [];
        
        cityInput.addEventListener('input', function() {
            const query = this.value.trim();
            
            clearTimeout(autocompleteTimeout);
            selectedIndex = -1;
            
            if (query.length < 2) {
                autocompleteDropdown.style.display = 'none';
                return;
            }
            
            autocompleteTimeout = setTimeout(async () => {
                try {
                    const suggestions = await safeFetchJson(`/api/cities/autocomplete?q=${encodeURIComponent(query)}`);
                    
                    if (!suggestions || !Array.isArray(suggestions)) {
                        autocompleteDropdown.style.display = 'none';
                        return;
                    }
                    
                    currentSuggestions = suggestions;
                    
                    if (suggestions.length > 0) {
                        autocompleteDropdown.innerHTML = suggestions.map((suggestion, index) => 
                            `<div class="autocomplete-item ${index === selectedIndex ? 'selected' : ''}" data-city="${suggestion.city}" data-index="${index}">
                                <span class="autocomplete-main">${suggestion.city}</span>
                                ${suggestion.subtitle ? `<span class="autocomplete-subtitle">${suggestion.subtitle}</span>` : ''}
                            </div>`
                        ).join('');
                        autocompleteDropdown.style.display = 'block';
                        
                    
                        autocompleteDropdown.querySelectorAll('.autocomplete-item').forEach(item => {
                            item.addEventListener('click', function() {
                                cityInput.value = this.dataset.city;
                                autocompleteDropdown.style.display = 'none';
                                cityInput.focus();
                            });
                        });
                    } else {
                        autocompleteDropdown.style.display = 'none';
                    }
                } catch (error) {
                    console.error('Ошибка автодополнения:', error);
                    autocompleteDropdown.style.display = 'none';
                }
            }, 300);
        });

        cityInput.addEventListener('keydown', function(e) {
            const items = autocompleteDropdown.querySelectorAll('.autocomplete-item');
            
            if (items.length === 0) return;
            
            if (e.key === 'ArrowDown') {
                e.preventDefault();
                selectedIndex = Math.min(selectedIndex + 1, items.length - 1);
                updateSelection(items);
            } else if (e.key === 'ArrowUp') {
                e.preventDefault();
                selectedIndex = Math.max(selectedIndex - 1, -1);
                updateSelection(items);
            } else if (e.key === 'Enter' && selectedIndex >= 0) {
                e.preventDefault();
                const selectedItem = items[selectedIndex];
                if (selectedItem) {
                    cityInput.value = selectedItem.dataset.city;
                    autocompleteDropdown.style.display = 'none';
                }
            } else if (e.key === 'Escape') {
                autocompleteDropdown.style.display = 'none';
                selectedIndex = -1;
            }
        });
        
        function updateSelection(items) {
            items.forEach((item, index) => {
                if (index === selectedIndex) {
                    item.classList.add('selected');
                    item.scrollIntoView({ block: 'nearest' });
                } else {
                    item.classList.remove('selected');
                }
            });
        }
        
        document.addEventListener('click', function(e) {
            if (!cityInput.contains(e.target) && !autocompleteDropdown.contains(e.target)) {
                autocompleteDropdown.style.display = 'none';
                selectedIndex = -1;
            }
        });
    }

    function initCategoryCards() {
        document.querySelectorAll('.category-card').forEach(card => {
            card.addEventListener('click', async function(e) {
                e.preventDefault();
                const category = this.dataset.category;
                
                try {
                    const hotels = await safeFetchJson(`/api/categories/${category}`);
                    
                    if (hotels && hotels.length > 0) {
                        const cities = [...new Set(hotels.map(h => h.city).filter(c => c != null))];
                        
                        if (cities.length > 0) {
                            window.location.href = `/home/hotels?city=${encodeURIComponent(cities[0])}`;
                        } else {
                            alert('Отели в этой категории не найдены');
                        }
                    } else {
                        alert('Отели в этой категории не найдены');
                    }
                } catch (error) {
                    console.error('Ошибка загрузки категории:', error);
                    alert('Не удалось загрузить отели категории');
                }
            });
        });
    }

    function applyFilters() {
        const sortBy = document.getElementById('sortBy')?.value;
        const sortDir = document.getElementById('sortDir')?.value;
        const size = document.getElementById('size')?.value;
        const currentPage = 0;
        const city = document.getElementById('city')?.value || '';
        
        const checkInDate = document.getElementById('checkInDate')?.value || '';
        const checkOutDate = document.getElementById('checkOutDate')?.value || '';
        const adults = document.getElementById('adults')?.value || '1';
        const children = document.getElementById('children')?.value || '0';
        
        let url = `/home/hotels?page=${currentPage}&size=${size}&sortBy=${sortBy}&sortDir=${sortDir}`;
        if (city) url += `&city=${encodeURIComponent(city)}`;
        if (checkInDate) url += `&checkInDate=${checkInDate}`;
        if (checkOutDate) url += `&checkOutDate=${checkOutDate}`;
        if (adults) url += `&adults=${adults}`;
        if (children) url += `&children=${children}`;
        
        window.location.href = url;
    }

    function initPriceSlider() {
        const minPriceInput = document.getElementById('minPrice');
        const maxPriceInput = document.getElementById('maxPrice');
        const minPriceSlider = document.getElementById('priceSliderMin');
        const maxPriceSlider = document.getElementById('priceSliderMax');
        const priceDisplay = document.getElementById('priceDisplay');
        
        if (!minPriceInput || !maxPriceInput || !minPriceSlider || !maxPriceSlider || !priceDisplay) {
            return;
        }
        
        function updatePriceDisplay() {
            const min = parseInt(minPriceInput.value) || 0;
            const max = parseInt(maxPriceInput.value) || 50000;
            priceDisplay.textContent = `${min.toLocaleString('ru-RU')} ₽ --- ${max.toLocaleString('ru-RU')} ₽`;
        }
        
        function syncSliderToInput(slider, input) {
            slider.value = input.value;
            updatePriceDisplay();
        }
        
        function syncInputToSlider(input, slider) {
            const value = parseInt(input.value) || 0;
            const min = parseInt(minPriceSlider.min);
            const max = parseInt(minPriceSlider.max);
            const clampedValue = Math.max(min, Math.min(max, value));
            input.value = clampedValue;
            slider.value = clampedValue;
            updatePriceDisplay();
        }
        
        minPriceInput.addEventListener('input', function() {
            syncInputToSlider(minPriceInput, minPriceSlider);
            if (parseInt(minPriceInput.value) > parseInt(maxPriceInput.value)) {
                maxPriceInput.value = minPriceInput.value;
                maxPriceSlider.value = minPriceInput.value;
            }
        });
        
        maxPriceInput.addEventListener('input', function() {
            syncInputToSlider(maxPriceInput, maxPriceSlider);
            if (parseInt(maxPriceInput.value) < parseInt(minPriceInput.value)) {
                minPriceInput.value = maxPriceInput.value;
                minPriceSlider.value = maxPriceInput.value;
            }
        });
        
        minPriceSlider.addEventListener('input', function() {
            syncSliderToInput(minPriceSlider, minPriceInput);
            if (parseInt(minPriceSlider.value) > parseInt(maxPriceSlider.value)) {
                maxPriceSlider.value = minPriceSlider.value;
                maxPriceInput.value = minPriceSlider.value;
            }
        });
        
        maxPriceSlider.addEventListener('input', function() {
            syncSliderToInput(maxPriceSlider, maxPriceInput);
            if (parseInt(maxPriceSlider.value) < parseInt(minPriceSlider.value)) {
                minPriceSlider.value = maxPriceSlider.value;
                minPriceInput.value = maxPriceSlider.value;
            }
        });
        
        updatePriceDisplay();
    }
    
    function initFiltersForm() {
        const filtersForm = document.getElementById('filtersForm');
        const sortBySelect = document.getElementById('sortBy');
        const sortDirSelect = document.getElementById('sortDir');
        
        if (!filtersForm) return;
        
        if (sortBySelect) {
            sortBySelect.addEventListener('change', function() {
                const hiddenSortBy = filtersForm.querySelector('input[name="sortBy"]');
                if (hiddenSortBy) {
                    hiddenSortBy.value = this.value;
                }
            });
        }
        
        if (sortDirSelect) {
            sortDirSelect.addEventListener('change', function() {
                const hiddenSortDir = filtersForm.querySelector('input[name="sortDir"]');
                if (hiddenSortDir) {
                    hiddenSortDir.value = this.value;
                }
            });
        }
    }


    function initPhoneMask() {
        const phoneInput = document.getElementById('phone');
        if (!phoneInput) return;

        function formatPhone(value) {
            let digits = value.replace(/\D/g, '');
            if (digits.length === 0) return '+7 (';
            
            if (digits[0] !== '7') {
                if (digits[0] === '8') {
                    digits = '7' + digits.substring(1);
                } else {
                    digits = '7' + digits;
                }
            }
            
            if (digits.length > 11) {
                digits = digits.substring(0, 11);
            }
            
            let formatted = '+7';
            if (digits.length > 1) {
                formatted += ' (' + digits.substring(1, 4);
            }
            if (digits.length >= 4) {
                formatted += ') ' + digits.substring(4, 7);
            }
            if (digits.length >= 7) {
                formatted += '-' + digits.substring(7, 9);
            }
            if (digits.length >= 9) {
                formatted += '-' + digits.substring(9, 11);
            }
            
            return formatted;
        }

        phoneInput.addEventListener('input', function(e) {
            e.target.value = formatPhone(e.target.value);
        });

        phoneInput.addEventListener('focus', function(e) {
            if (!e.target.value || e.target.value === '+7 (') {
                e.target.value = '+7 (';
            }
        });

        phoneInput.addEventListener('paste', function(e) {
            e.preventDefault();
            let pasted = (e.clipboardData || window.clipboardData).getData('text');
            let digits = pasted.replace(/\D/g, '');
            
            if (digits.length > 0 && digits[0] !== '7') {
                if (digits[0] === '8') {
                    digits = '7' + digits.substring(1);
                } else {
                    digits = '7' + digits;
                }
            }
            
            if (digits.length > 11) {
                digits = digits.substring(0, 11);
            }
            
            this.value = formatPhone(digits);
            this.dispatchEvent(new Event('input'));
        });
    }

    function formatDateForDisplay(dateStr) {
        if (!dateStr) return '';
        const date = new Date(dateStr);
        const day = String(date.getDate()).padStart(2, '0');
        const month = String(date.getMonth() + 1).padStart(2, '0');
        const year = date.getFullYear();
        return day + '.' + month + '.' + year;
    }

    function initDateDisplay() {
        const checkInElement = document.getElementById('displayCheckInDate');
        const checkOutElement = document.getElementById('displayCheckOutDate');
        
        if (checkInElement && checkInElement.dataset.date) {
            checkInElement.textContent = formatDateForDisplay(checkInElement.dataset.date);
        }
        
        if (checkOutElement && checkOutElement.dataset.date) {
            checkOutElement.textContent = formatDateForDisplay(checkOutElement.dataset.date);
        }
    }

    // Загрузка последних параметров поиска из cookie
    function loadLastSearchFromCookies() {
        try {
            const all = document.cookie || '';
            const parts = all.split(';').map(p => p.trim());
            const item = parts.find(p => p.startsWith('lastSearch='));
            if (!item) return;

            const json = decodeURIComponent(item.substring('lastSearch='.length));
            const data = JSON.parse(json);

            const cityInput = document.getElementById('city');
            const checkInInput = document.getElementById('checkIn') || document.getElementById('checkInDate');
            const checkOutInput = document.getElementById('checkOut') || document.getElementById('checkOutDate');
            const guestsInput = document.getElementById('guests');

            if (cityInput && !cityInput.value && data.city) {
                cityInput.value = data.city;
            }
            if (checkInInput && !checkInInput.value && data.checkIn) {
                checkInInput.value = data.checkIn;
            }
            if (checkOutInput && !checkOutInput.value && data.checkOut) {
                checkOutInput.value = data.checkOut;
            }
            if (guestsInput && !guestsInput.value && data.guests) {
                guestsInput.value = data.guests;
            }
        } catch (err) {
            console.warn('Unable to load search params from cookies:', err);
        }
    }

    document.addEventListener('DOMContentLoaded', function() {
        initSearchForm();
        initCityAutocomplete();
        initCategoryCards();
        initPriceSlider();
        initFiltersForm();
        initPhoneMask();
        initDateDisplay();
        loadLastSearchFromCookies();
        
        document.getElementById('size')?.addEventListener('change', function() {
            applyFilters();
        });
    });

    window.HotelBooking = {
        applyFilters: applyFilters,
        safeFetch: safeFetch,
        safeFetchJson: safeFetchJson
    };
})();

