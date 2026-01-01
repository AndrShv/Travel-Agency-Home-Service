document.addEventListener('DOMContentLoaded', function () {
    // Инициализация AOS
    if (typeof AOS !== 'undefined') {
        AOS.init({ duration: 800, once: true });
    }

    // Элементы
    const filterForm = document.getElementById('filterForm');
    const filterButtons = document.querySelectorAll('.btn-filter');
    const clearFiltersBtn = document.getElementById('clearFilters');
    const sortSelect = document.getElementById('sortSelect');

    // --- Вспомогательные функции ---

    // Получение CSRF токена
    function getCsrfToken() {
        // Поиск в мета-теге (стандартный для Spring Security)
        const tokenMeta = document.querySelector('meta[name="_csrf"]');
        if (tokenMeta) {
            return tokenMeta.getAttribute('content');
        }

        // Поиск в cookie (если используется другой механизм)
        const match = document.cookie.match(/XSRF-TOKEN=([^;]+)/);
        return match ? match[1] : '';
    }

    // Toast уведомления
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
        // Проверяем наличие Bootstrap (bsToast)
        if (typeof bootstrap !== 'undefined' && bootstrap.Toast) {
            const bsToast = new bootstrap.Toast(toastEl, { delay: 3000 });
            bsToast.show();

            // Удаляем toast после скрытия
            toastEl.addEventListener('hidden.bs.toast', () => {
                toastEl.remove();
            });
        }
    }

    // Обновление счетчика корзины при загрузке страницы
    function updateCartBadge() {
        fetch('/cart/count')
            .then(r => r.json())
            .then(data => {
                const cartBadge = document.getElementById('cartBadge');
                if (cartBadge) {
                    // Используем data.count, data.totalItems или data.cartSize
                    cartBadge.textContent = data.count !== undefined ? data.count :
                                            data.totalItems !== undefined ? data.totalItems :
                                            data.cartSize !== undefined ? data.cartSize : 0;
                }
            })
            .catch(err => console.error('Error loading cart count:', err));
    }


    // --- Обработчики каталога/главной страницы (GET/POST) ---

    // 1. Обработка кнопок фильтров
    filterButtons.forEach(btn => {
        btn.addEventListener('click', function(e) {
            e.preventDefault();
            const filterType = btn.getAttribute('data-filter');
            const filterValue = btn.getAttribute('data-value');

            // 1. Обновляем скрытое поле в форме
            const hiddenInput = document.getElementById(filterType + 'Filter');
            if (hiddenInput) {
                hiddenInput.value = filterValue;
            }

            // 2. Обновляем активный класс
            const parent = btn.parentElement;
            parent.querySelectorAll('.btn-filter').forEach(b => b.classList.remove('active'));
            btn.classList.add('active');

            // 3. Отправляем форму
            if (filterForm) filterForm.submit();
        });
    });

    // 2. Обработка формы фильтров (submit)
    // Оставляем пустой обработчик, чтобы форма отправлялась по умолчанию.
    if (filterForm) {
        filterForm.addEventListener('submit', function(e) {
            // Убеждаемся, что при отправке формы через input[type="submit"]
            // скрытые поля уже содержат нужные значения.
            // Ничего не делаем, чтобы форма отправилась (GET).
        });
    }

    // 3. Обработка кнопки "Clear Filters" (вызываем глобальную функцию)
    // Слушатель удален, так как используется глобальная функция clearFilters() через onclick.

    // --- Глобальные функции для Tour Card (AJAX) ---

    // Добавление в корзину
    window.addToCart = function(button) {
        const tourId = button.getAttribute('data-tour-id');

        fetch('/cart/add/' + tourId, {
            method: 'POST',
            headers: {
                'X-CSRF-TOKEN': getCsrfToken(),
                'Content-Type': 'application/json'
            }
        })
        .then(r => {
            if (!r.ok) throw new Error('Response not OK or status code indicates failure.');
            return r.json();
        })
        .then(data => {
            const cartBadge = document.getElementById('cartBadge');
            if (cartBadge) {
                cartBadge.textContent = data.totalItems !== undefined ? data.totalItems :
                                        data.cartSize !== undefined ? data.cartSize :
                                        parseInt(cartBadge.textContent) + 1;
            }
            showToast('Tour added to cart!', 'success');
        })
        .catch(err => {
            console.error('Error adding to cart:', err);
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
        .then(r => {
            if (!r.ok) throw new Error('Response not OK or status code indicates failure.');
            return r.json();
        })
        .then(data => {
            // Переключаем иконку (если сервер подтвердил успех)
            if (data.isFavorite !== undefined) {
                if (data.isFavorite) {
                    icon.classList.remove('far'); // пустое сердце
                    icon.classList.add('fas');    // заполненное сердце
                } else {
                    icon.classList.remove('fas');
                    icon.classList.add('far');
                }
            } else {
                // Если сервер не вернул isFavorite, делаем простое переключение
                 icon.classList.toggle('far');
                 icon.classList.toggle('fas');
            }
            showToast(data.message || 'Favorite updated!', 'success');
        })
        .catch(err => {
            console.error('Error toggling favorite:', err);
            showToast('Error updating favorites', 'danger');
        });
    };


    // --- Логика формы (Image Preview) ---

    const imageInput = document.getElementById('imageUrlInput');
    const imagePreview = document.getElementById('imagePreview');
    // Предполагаем, что #noPreview - это элемент для "нет превью"
    const noPreview = document.getElementById('noPreview');

    if (imageInput && imagePreview) {
        function updatePreview() {
            const url = imageInput.value.trim();

            if (url) {
                imagePreview.src = url;
                imagePreview.style.display = 'block';
                if (noPreview) noPreview.style.display = 'none';

                // Обработчик ошибки: если изображение не загрузилось, скрываем его
                imagePreview.onerror = function() {
                    imagePreview.style.display = 'none';
                    if (noPreview) noPreview.style.display = 'flex';
                };
            } else {
                imagePreview.style.display = 'none';
                if (noPreview) noPreview.style.display = 'flex';
            }
        }

        imageInput.addEventListener('input', updatePreview);
        // Вызываем при загрузке страницы, чтобы отобразить существующее изображение
        updatePreview();
    }

    // --- Запуск при загрузке ---
    updateCartBadge();
});

// --- ГЛОБАЛЬНАЯ ФУНКЦИЯ ДЛЯ ОЧИСТКИ ФИЛЬТРОВ (Должна быть доступна через onclick) ---
function clearFilters() {
    const filterForm = document.getElementById('filterForm');
    if (!filterForm) return;

    // Очищаем все поля формы, кроме 'page' и 'size'
    const inputs = filterForm.querySelectorAll('input[type="text"], input[type="number"], input[type="hidden"]');
    inputs.forEach(input => {
        if (input.name !== 'page' && input.name !== 'size') {
            input.value = '';
        }
    });

    // Сбрасываем сортировку
    const sortSelect = document.getElementById('sortSelect');
    if (sortSelect) {
        sortSelect.value = 'hot';
    }

    // Убираем активные классы и активируем "All"/"Any"
    document.querySelectorAll('.btn-filter').forEach(b => b.classList.remove('active'));
    document.querySelectorAll('.btn-filter[data-value=""]').forEach(btn => {
        btn.classList.add('active');
    });

    // Отправляем форму для перезагрузки страницы
    filterForm.submit();
}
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
        const url = new URL(window.location);
        url.searchParams.set('lang', preferredLang);
        window.location.href = url.toString();
    }
});