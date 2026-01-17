// =======================================================
// 1. ГЛОБАЛЬНЫЕ ВСПОМОГАТЕЛЬНЫЕ ФУНКЦИИ
// =======================================================

/**
 * Отображает Toast уведомление.
 */
function showToast(message, type = 'success') {
    const toastContainer = document.getElementById('toastContainer');
    if (!toastContainer) {
        console.log(`[Toast ${type.toUpperCase()}]: ${message}`);
        return;
    }

    const bgColor = type === 'success' ? 'success' : type === 'error' || type === 'danger' ? 'danger' : 'info';

    const toastHtml = `
        <div class="toast align-items-center text-white bg-${bgColor} border-0" role="alert" aria-live="assertive" aria-atomic="true" data-bs-delay="5000">
            <div class="d-flex">
                <div class="toast-body">${message}</div>
                <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast" aria-label="Close"></button>
            </div>
        </div>
    `;

    toastContainer.insertAdjacentHTML('beforeend', toastHtml);
    const toastEl = toastContainer.lastElementChild;
    const toast = new bootstrap.Toast(toastEl);
    toast.show();

    toastEl.addEventListener('hidden.bs.toast', () => toastEl.remove());
}


/**
 * Добавляет тур в корзину через AJAX.
 * @param {HTMLElement} button - Элемент кнопки "Book Now".
 */
window.addToCart = function(button) {
    const tourId = button.getAttribute('data-tour-id');

    // Логика CSRF удалена

    button.disabled = true;

    fetch('/cart/add/' + tourId, {
        method: 'POST',
        headers: {
            // Заголовки CSRF удалены
            'Content-Type': 'application/json',
            'X-Requested-With': 'XMLHttpRequest'
        }
    })
    .then(r => {
        // Проверка на ошибку аутентификации/авторизации
        if (r.status === 403) {
            showToast('Authorization failed. Please log in.', 'danger');
            throw new Error('403 Forbidden: Check authentication or user role.');
        }
        if (!r.ok) throw new Error(`HTTP error! status: ${r.status}`);

        const contentType = r.headers.get("content-type");
        if (contentType && contentType.indexOf("application/json") !== -1) {
            return r.json();
        }
        // Если ответ не JSON, возвращаем пустой объект
        return {};
    })
    .then(data => {
        const cartBadge = document.getElementById('cartBadge');
        if (cartBadge && data.cartCount !== undefined) {
            cartBadge.textContent = data.cartCount;
        }
        showToast(data.message || 'Tour added to cart!', 'success');
    })
    .catch(err => {
        console.error('Error adding to cart:', err);
        // Если ошибка 403 не была поймана выше, выводим общую ошибку
        if (!err.message.includes('403')) {
            showToast('Error adding to cart. Please try again.', 'danger');
        }
    })
    .finally(() => {
        button.disabled = false;
    });
};


// =======================================================
// 2. DOMContentLoaded (Логика фильтрации и инициализация)
// =======================================================

document.addEventListener('DOMContentLoaded', () => {
    // Инициализация AOS
    if (typeof AOS !== 'undefined') {
        AOS.init({ duration: 800, once: true });
    }

    // --- Элементы ---
    const filtersForm = document.getElementById('catalogFilters');
    const toursGrid = document.getElementById('toursGrid');
    const sortSelect = document.getElementById('sortSelect');
    const clearFiltersBtn = document.getElementById('clearFilters');
    const filterButtons = document.querySelectorAll('.btn-filter');
    const departureCitySelect = document.getElementById('departureCityFilter');
    const arrivalCitySelect = document.getElementById('arrivalCityFilter');
    const searchInput = document.getElementById('searchInput');
    const filtersToggle = document.getElementById('filtersToggle');
    const filtersSidebar = document.getElementById('filtersSidebar');

    // Элементы для Price Range
    const minPriceRange = document.getElementById('minPrice');
    const maxPriceRange = document.getElementById('maxPrice');
    const minPriceInput = document.getElementById('minPriceInput');
    const maxPriceInput = document.getElementById('maxPriceInput');
    const minPriceDisplay = document.getElementById('minPriceDisplay');
    const maxPriceDisplay = document.getElementById('maxPriceDisplay');

    // Элементы для скрытых полей
    const typeHidden = document.getElementById('typeHidden');
    const transferTypeHidden = document.getElementById('transferTypeHidden');
    const hotelTypeHidden = document.getElementById('hotelTypeHidden');


    // --- State management ---
    let currentFilters = {
        page: 0,
        size: 12,
        sort: 'isHot',
        type: '',
        transferType: '',
        hotelType: '',
        minPrice: 100,
        maxPrice: 5000,
        search: '',
        departureCity: '',
        arrivalCity: ''
    };

    /**
     * Загружает туры через AJAX с учетом текущих фильтров.
     */
    function loadTours() {
        const params = new URLSearchParams();

        // Обновление состояния фильтров из DOM перед загрузкой
        currentFilters.search = searchInput ? searchInput.value.trim() : '';
        currentFilters.minPrice = minPriceRange ? parseInt(minPriceRange.value) : 100;
        currentFilters.maxPrice = maxPriceRange ? parseInt(maxPriceRange.value) : 5000;
        currentFilters.sort = sortSelect ? sortSelect.value : 'isHot';
        currentFilters.departureCity = departureCitySelect ? departureCitySelect.value : '';
        currentFilters.arrivalCity = arrivalCitySelect ? arrivalCitySelect.value : '';

        // Коррекция min/max, если они пересекаются
        if (currentFilters.minPrice > currentFilters.maxPrice) {
            currentFilters.minPrice = currentFilters.maxPrice;
        }

        // Заполнение URL-параметров
        Object.keys(currentFilters).forEach(key => {
            if (currentFilters[key] !== '' && currentFilters[key] !== null && currentFilters[key] !== undefined) {
                params.append(key, currentFilters[key]);
            }
        });

        // Визуальный индикатор загрузки
        toursGrid.innerHTML = `
            <div class="col-12 text-center py-5">
                <div class="spinner-border text-primary" role="status"><span class="visually-hidden">Loading...</span></div>
                <p class="mt-3">Loading tours...</p>
            </div>
        `;

        // Обновление URL в браузере
        window.history.pushState(currentFilters, '', `/tours?${params.toString()}`);

        fetch(`/tours?${params.toString()}`, {
            method: 'GET',
            headers: {
                'X-Requested-With': 'XMLHttpRequest' // Важно для Spring, чтобы он знал, что это AJAX-запрос
            }
        })
        .then(response => {
            if (!response.ok) throw new Error(`HTTP error! status: ${response.status}`);
            return response.text();
        })
        .then(html => {
            const parser = new DOMParser();
            // Spring возвращает фрагмент, который нужно парсить как HTML
            const doc = parser.parseFromString(html, 'text/html');

            // Находим и обновляем сетку туров
            const toursContent = doc.querySelector('#toursGrid');
            if (toursContent) {
                // Обновляем только содержимое, а не сам элемент
                document.getElementById('toursGrid').innerHTML = toursContent.innerHTML;
                if (typeof AOS !== 'undefined') AOS.refresh();
            }

            // Находим и обновляем пагинацию
            const paginationContainer = document.querySelector('.pagination') ? document.querySelector('.pagination').parentElement : null;
            const newPagination = doc.querySelector('.pagination');

            if (paginationContainer && newPagination) {
                 const newNav = doc.querySelector('nav[aria-label="Page navigation"]');
                 if (newNav) {
                    paginationContainer.innerHTML = newNav.outerHTML;
                    attachPaginationListeners();
                 }
            } else if (paginationContainer) {
                 // Если новой пагинации нет, но контейнер есть, очищаем его
                 paginationContainer.innerHTML = '';
            }

            // Обновляем состояние кнопок фильтров
            updateFilterButtonStates();
        })
        .catch(error => {
            console.error('Error loading tours:', error);
            showToast('Error loading tours. Please try again.', 'danger');
        });
    }

    /**
     * Обновляет активное состояние кнопок фильтрации.
     */
    function updateFilterButtonStates() {
        filterButtons.forEach(btn => {
            const filterType = btn.getAttribute('data-filter');
            const filterValue = btn.getAttribute('data-value');

            btn.classList.remove('active');

            if (currentFilters[filterType] === filterValue) {
                btn.classList.add('active');
            }
        });

        // Обновление скрытых полей для формы POST/GET, если они отправляются
        if(typeHidden) typeHidden.value = currentFilters.type;
        if(transferTypeHidden) transferTypeHidden.value = currentFilters.transferType;
        if(hotelTypeHidden) hotelTypeHidden.value = currentFilters.hotelType;
    }

    /**
     * Прикрепляет слушатели к ссылкам пагинации.
     */
    function attachPaginationListeners() {
        const paginationLinks = document.querySelectorAll('.pagination .page-link');
        paginationLinks.forEach(link => {
            // Удаляем старые слушатели, чтобы избежать двойного вызова
            link.removeEventListener('click', handlePaginationClick);
            link.addEventListener('click', handlePaginationClick);
        });
    }

    /**
     * Обработчик клика для пагинации.
     */
    function handlePaginationClick(e) {
        e.preventDefault();
        const url = new URL(this.href);
        const page = url.searchParams.get('page');
        if (page !== null) {
            currentFilters.page = parseInt(page);
            loadTours();
            window.scrollTo({ top: 0, behavior: 'smooth' });
        }
    }

    // --- Инициализация и слушатели событий ---

    // 1. Форма фильтрации (по сабмиту или изменению select)
    if (filtersForm) {
        filtersForm.addEventListener('submit', (e) => {
            e.preventDefault();
            currentFilters.page = 0;
            loadTours();
        });
    }

    // 2. Кнопки фильтрации (Tour Type, Transport, Hotel Stars)
    filterButtons.forEach(button => {
        button.addEventListener('click', function() {
            const filterType = this.getAttribute('data-filter');
            const filterValue = this.getAttribute('data-value');

            // Если повторное нажатие на активную кнопку, сбрасываем фильтр
            if (currentFilters[filterType] === filterValue) {
                currentFilters[filterType] = '';
            } else {
                currentFilters[filterType] = filterValue;
            }

            currentFilters.page = 0;
            loadTours();
        });
    });

    // 3. Выбор городов
    if (departureCitySelect) {
        departureCitySelect.addEventListener('change', function() {
            currentFilters.departureCity = this.value;
            currentFilters.page = 0;
            loadTours();
        });
    }

    if (arrivalCitySelect) {
        arrivalCitySelect.addEventListener('change', function() {
            currentFilters.arrivalCity = this.value;
            currentFilters.page = 0;
            loadTours();
        });
    }

    // 4. Сортировка
    if (sortSelect) {
        sortSelect.addEventListener('change', () => {
            currentFilters.sort = sortSelect.value;
            currentFilters.page = 0;
            loadTours();
        });
    }

    // 5. Очистка фильтров
    if (clearFiltersBtn) {
        clearFiltersBtn.addEventListener('click', () => {
            currentFilters = {
                page: 0, size: 12, sort: 'isHot', type: '',
                transferType: '', hotelType: '', minPrice: 100, maxPrice: 5000,
                search: '', departureCity: '', arrivalCity: ''
            };

            // Сброс DOM-элементов
            if (filtersForm) filtersForm.reset();
            if (sortSelect) sortSelect.value = 'isHot';
            if (minPriceRange) minPriceRange.value = 100;
            if (maxPriceRange) maxPriceRange.value = 5000;
            if (searchInput) searchInput.value = '';

            updatePriceRangeUI();
            updateFilterButtonStates(); // для сброса активных кнопок

            loadTours();
            showToast('All filters cleared', 'info');
        });
    }

    // 6. Мобильный переключатель фильтров
    if (filtersToggle && filtersSidebar) {
        filtersToggle.addEventListener('click', () => {
            filtersSidebar.classList.toggle('active');
            filtersToggle.classList.toggle('active');
            document.body.classList.toggle('filters-open');
        });
    }

    // 7. Логика Price Range
    function updatePriceRangeUI() {
        if (!minPriceRange || !maxPriceRange || !minPriceDisplay || !maxPriceDisplay) return;

        const minVal = parseInt(minPriceRange.value);
        const maxVal = parseInt(maxPriceRange.value);

        if (minVal > maxVal) {
             // Корректировка, если мин больше макс
             minPriceRange.value = maxVal;
             minPriceInput.value = maxVal;
             currentFilters.minPrice = maxVal;
        } else {
             currentFilters.minPrice = minVal;
        }

        currentFilters.maxPrice = maxVal;

        minPriceDisplay.textContent = minPriceRange.value;
        maxPriceDisplay.textContent = maxPriceRange.value;
        minPriceInput.value = minPriceRange.value;
        maxPriceInput.value = maxPriceRange.value;
    }

    if (minPriceRange && maxPriceRange) {
        [minPriceRange, maxPriceRange].forEach(range => {
            range.addEventListener('input', updatePriceRangeUI);
            range.addEventListener('change', () => {
                currentFilters.page = 0;
                loadTours();
            });
        });

        [minPriceInput, maxPriceInput].forEach(input => {
            input.addEventListener('change', function() {
                const isMin = this.id.includes('min');
                const currentRange = isMin ? minPriceRange : maxPriceRange;

                let val = parseInt(this.value);
                const minLimit = parseInt(currentRange.min);
                const maxLimit = parseInt(currentRange.max);

                if (val < minLimit) val = minLimit;
                if (val > maxLimit) val = maxLimit;

                this.value = val;
                currentRange.value = val;

                updatePriceRangeUI();
                currentFilters.page = 0;
                loadTours();
            });
        });

        // Инициализация UI и состояния из DOM при загрузке
        updatePriceRangeUI();
    }

    // 8. Инициализация (Первоначальная загрузка)
    // loadTours(); // Закомментировано, так как первый рендеринг происходит на стороне сервера
    attachPaginationListeners();
    updateFilterButtonStates(); // Убеждаемся, что кнопки отражают состояние из URL при загрузке
});

// =======================================================
// 3. ДОПОЛНИТЕЛЬНАЯ ЛОГИКА (Язык)
// =======================================================

// Сохранение выбора языка
document.querySelectorAll('.dropdown-item[href*="lang="]').forEach(item => {
    item.addEventListener('click', function(e) {
        const lang = this.href.split('lang=')[1];
        localStorage.setItem('preferredLanguage', lang);
    });
});

// Автоматическая установка языка при загрузке
window.addEventListener('DOMContentLoaded', function() {
    const preferredLang = localStorage.getItem('preferredLanguage');
    if (preferredLang && !window.location.search.includes('lang=')) {
        // Заменяем window.location.href на window.location.replace, чтобы не добавлять лишнюю запись в историю
        const url = new URL(window.location);
        url.searchParams.set('lang', preferredLang);
        window.location.replace(url.toString());
    }
});