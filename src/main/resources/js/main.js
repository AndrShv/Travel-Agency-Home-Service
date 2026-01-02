document.addEventListener('DOMContentLoaded', function () {
    // 1. Инициализация анимаций AOS
    if (typeof AOS !== 'undefined') {
        AOS.init({ duration: 800, once: true });
    }

    // 2. Основные элементы
    const filterForm = document.getElementById('filterForm');
    const toursContainer = document.getElementById('toursContainer');
    const sortSelect = document.getElementById('sortSelect');

    // --- Вспомогательные функции ---

    // Получение CSRF токена для POST запросов (Spring Security)
    function getCsrfToken() {
        const tokenMeta = document.querySelector('meta[name="_csrf"]');
        return tokenMeta ? tokenMeta.getAttribute('content') : '';
    }

    // Toast уведомления (красивые всплывашки)
    function showToast(message, type = 'success') {
        const toastContainer = document.getElementById('toastContainer');
        if (!toastContainer) return;

        const id = 'toast-' + Date.now();
        const icon = type === 'success' ? 'fa-check-circle' : 'fa-exclamation-circle';
        const bgClass = type === 'success' ? 'text-bg-success' :
                        type === 'danger' ? 'text-bg-danger' : 'text-bg-info';

        toastContainer.insertAdjacentHTML('beforeend', `
            <div class="toast align-items-center ${bgClass} border-0" role="alert" id="${id}">
                <div class="d-flex">
                    <div class="toast-body">
                        <i class="fas ${icon} me-2"></i>${message}
                    </div>
                    <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast"></button>
                </div>
            </div>
        `);

        const toastEl = document.getElementById(id);
        if (typeof bootstrap !== 'undefined' && bootstrap.Toast) {
            const bsToast = new bootstrap.Toast(toastEl, { delay: 3000 });
            bsToast.show();
            toastEl.addEventListener('hidden.bs.toast', () => toastEl.remove());
        }
    }

    // Обновление счетчика корзины
    function updateCartBadge() {
        fetch('/cart/count')
            .then(r => r.json())
            .then(data => {
                const cartBadge = document.getElementById('cartBadge');
                if (cartBadge) {
                    cartBadge.textContent = data.count !== undefined ? data.count :
                                            data.totalItems !== undefined ? data.totalItems :
                                            data.cartSize !== undefined ? data.cartSize : 0;
                }
            })
            .catch(err => console.error('Error loading cart count:', err));
    }

    // --- AJAX Логика загрузки контента ---

    function loadTours(url) {
        if (!toursContainer) return;

        // Показываем состояние загрузки
        toursContainer.style.opacity = '0.5';

        fetch(url, {
            headers: { 'X-Requested-With': 'XMLHttpRequest' }
        })
        .then(response => {
            if (!response.ok) throw new Error('Network response was not ok');
            return response.text();
        })
        .then(html => {
            // Заменяем содержимое контейнера фрагментом, который прислал сервер
            toursContainer.innerHTML = html;
            toursContainer.style.opacity = '1';

            // Перезапускаем AOS для новых карточек
            if (typeof AOS !== 'undefined') AOS.refresh();

            // Обновляем URL в браузере без перезагрузки
            window.history.pushState({}, '', url);
        })
        .catch(err => {
            console.error('AJAX Error:', err);
            toursContainer.style.opacity = '1';
            showToast('Error loading tours', 'danger');
        });
    }

    // --- Обработчики фильтров и сортировки ---

    // 1. Кнопки фильтров (Rest, Plane, 5 Stars и т.д.) через делегирование
    document.addEventListener('click', function(e) {
        const btn = e.target.closest('.btn-filter');
        if (!btn || !btn.dataset.filter) return;

        e.preventDefault();
        const filterType = btn.getAttribute('data-filter');
        const filterValue = btn.getAttribute('data-value');

        // Обновляем скрытое поле
        const hiddenInput = document.getElementById(filterType + 'Filter');
        if (hiddenInput) {
            hiddenInput.value = filterValue;
        }

        // Визуально меняем активную кнопку в группе
        const group = btn.closest('.btn-group-toggle');
        if (group) {
            group.querySelectorAll('.btn-filter').forEach(b => b.classList.remove('active'));
            btn.classList.add('active');
        }

        // Сбрасываем страницу на 0 при новом фильтре
        const pageInput = document.getElementById('pageInput');
        if (pageInput) pageInput.value = 0;

        // Отправляем форму через AJAX
        filterForm.dispatchEvent(new Event('submit'));
    });

    // 2. Смена сортировки
    if (sortSelect) {
        sortSelect.addEventListener('change', () => {
            filterForm.dispatchEvent(new Event('submit'));
        });
    }

    // 3. Сабмит формы (AJAX)
    if (filterForm) {
        filterForm.addEventListener('submit', function(e) {
            e.preventDefault();

            const formData = new FormData(filterForm);
            const params = new URLSearchParams(formData).toString();
            const action = filterForm.getAttribute('action') || '/main';

            loadTours(action + '?' + params);
        });
    }

    // 4. Пагинация (AJAX)
    document.addEventListener('click', function(e) {
        const link = e.target.closest('.page-link');
        if (!link || !link.href || !link.href.includes('/main')) return;

        e.preventDefault();
        loadTours(link.href);

        // Плавный скролл к началу списка
        const toursContent = document.getElementById('toursContent');
        if (toursContent) toursContent.scrollIntoView({ behavior: 'smooth' });
    });

    // --- Глобальные функции для карточек (AJAX) ---

    // Добавление в корзину
    window.addToCart = function(button) {
        const tourId = button.getAttribute('data-tour-id');

        fetch('/cart/add/' + tourId, {
            method: 'POST',
            headers: {
                'X-CSRF-TOKEN': getCsrfToken(),
                'Content-Type': 'application/json',
                'X-Requested-With': 'XMLHttpRequest'
            }
        })
        .then(r => {
            if (!r.ok) throw new Error('Failure');
            return r.json();
        })
        .then(data => {
            const cartBadge = document.getElementById('cartBadge');
            if (cartBadge) {
                cartBadge.textContent = data.totalItems || data.cartSize || data.count || (parseInt(cartBadge.textContent) + 1);
            }
            showToast('Tour added to cart!', 'success');
        })
        .catch(err => {
            console.error('Cart error:', err);
            showToast('Error adding to cart', 'danger');
        });
    };

    // Избранное
    window.toggleFavorite = function(button) {
        const tourId = button.getAttribute('data-tour-id');
        const icon = button.querySelector('i');

        fetch('/favorites/toggle/' + tourId, {
            method: 'POST',
            headers: {
                'X-CSRF-TOKEN': getCsrfToken(),
                'Content-Type': 'application/json'
            }
        })
        .then(r => r.json())
        .then(data => {
            if (data.isFavorite) {
                icon.classList.replace('far', 'fas');
                icon.classList.add('text-danger');
            } else {
                icon.classList.replace('fas', 'far');
                icon.classList.remove('text-danger');
            }
            showToast(data.message || 'Favorite updated!', 'success');
        })
        .catch(err => {
            console.error('Favorite error:', err);
            showToast('Error updating favorites', 'danger');
        });
    };

    // --- Языковая логика ---
    document.querySelectorAll('.dropdown-item[href*="lang="]').forEach(item => {
        item.addEventListener('click', function() {
            const lang = this.href.split('lang=')[1].split('&')[0];
            localStorage.setItem('preferredLanguage', lang);
        });
    });

    // --- Запуск ---
    updateCartBadge();
});

// Глобальная очистка фильтров
function clearFilters() {
    window.location.href = '/main'; // Самый надежный способ сброса всего состояния
}