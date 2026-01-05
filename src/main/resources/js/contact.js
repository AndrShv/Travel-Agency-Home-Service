  // Initialize AOS (Animate On Scroll)
    AOS.init({
        duration: 600,
        easing: 'ease-in-out',
        once: true
    });

    // Filter functionality
    document.querySelectorAll('.btn-filter').forEach(button => {
        button.addEventListener('click', function() {
            const filterType = this.getAttribute('data-filter');
            const filterValue = this.getAttribute('data-value');

            // Remove active class from siblings
            this.parentNode.querySelectorAll('.btn-filter').forEach(btn => {
                btn.classList.remove('active');
            });

            // Add active class to clicked button
            this.classList.add('active');

            // Here you would typically send an AJAX request to filter tours
            console.log(`Filter: ${filterType}, Value: ${filterValue}`);
            filterTours();
        });
    });

    // Price range functionality
    const minPriceSlider = document.getElementById('minPrice');
    const maxPriceSlider = document.getElementById('maxPrice');
    const minPriceInput = document.getElementById('minPriceInput');
    const maxPriceInput = document.getElementById('maxPriceInput');
    const minPriceDisplay = document.getElementById('minPriceDisplay');
    const maxPriceDisplay = document.getElementById('maxPriceDisplay');

    function updatePriceDisplay() {
        const minVal = parseInt(minPriceSlider.value);
        const maxVal = parseInt(maxPriceSlider.value);

        if (minVal > maxVal - 100) {
            minPriceSlider.value = maxVal - 100;
        }

        minPriceDisplay.textContent = minPriceSlider.value;
        maxPriceDisplay.textContent = maxPriceSlider.value;
        minPriceInput.value = minPriceSlider.value;
        maxPriceInput.value = maxPriceSlider.value;
    }

    minPriceSlider.addEventListener('input', updatePriceDisplay);
    maxPriceSlider.addEventListener('input', updatePriceDisplay);

    minPriceInput.addEventListener('input', function() {
        minPriceSlider.value = this.value;
        updatePriceDisplay();
    });

    maxPriceInput.addEventListener('input', function() {
        maxPriceSlider.value = this.value;
        updatePriceDisplay();
    });

    // View toggle functionality
    document.querySelectorAll('.view-btn').forEach(btn => {
        btn.addEventListener('click', function() {
            // Remove active class from all view buttons
            document.querySelectorAll('.view-btn').forEach(b => b.classList.remove('active'));

            // Add active class to clicked button
            this.classList.add('active');

            const viewType = this.getAttribute('data-view');
            const toursGrid = document.getElementById('toursGrid');

            if (viewType === 'list') {
                toursGrid.classList.add('list-view');
                toursGrid.classList.remove('row');
            } else {
                toursGrid.classList.remove('list-view');
                toursGrid.classList.add('row');
            }
        });
    });

    // Sort functionality
    document.getElementById('sortSelect').addEventListener('change', function() {
        const sortValue = this.value;
        console.log(`Sort by: ${sortValue}`);
        // Here you would implement the sorting logic
        sortTours(sortValue);
    });

    // Search functionality
    document.getElementById('searchInput').addEventListener('input', function() {
        const searchQuery = this.value;
        console.log(`Search: ${searchQuery}`);
        // Here you would implement the search logic
        searchTours(searchQuery);
    });

    // Clear filters
    document.getElementById('clearFilters').addEventListener('click', function() {
        // Reset all filters to default
        document.querySelectorAll('.btn-filter').forEach(btn => {
            btn.classList.remove('active');
        });
        document.querySelectorAll('.btn-filter[data-value=""]').forEach(btn => {
            btn.classList.add('active');
        });

        // Reset price range
        minPriceSlider.value = 100;
        maxPriceSlider.value = 5000;
        updatePriceDisplay();

        // Reset search
        document.getElementById('searchInput').value = '';

        // Reset sort
        document.getElementById('sortSelect').value = 'popular';

        // Clear date inputs
        document.querySelectorAll('.date-input').forEach(input => {
            input.value = '';
        });

        // Clear duration inputs
        document.querySelectorAll('.duration-selector input').forEach(input => {
            input.value = '';
        });

        // Clear destination selects
        document.querySelectorAll('select').forEach(select => {
            if (select.id !== 'sortSelect') {
                select.selectedIndex = 0;
            }
        });

        filterTours();
    });

    // Mobile filters toggle
    document.getElementById('filtersToggle').addEventListener('click', function() {
        const sidebar = document.getElementById('filtersSidebar');
        sidebar.classList.toggle('show');

        // Create overlay for mobile
        if (sidebar.classList.contains('show')) {
            const overlay = document.createElement('div');
            overlay.className = 'position-fixed top-0 start-0 w-100 h-100';
            overlay.style.backgroundColor = 'rgba(0,0,0,0.5)';
            overlay.style.zIndex = '1040';
            overlay.addEventListener('click', function() {
                sidebar.classList.remove('show');
                this.remove();
            });
            document.body.appendChild(overlay);
        }
    });

    // Form submission
    document.getElementById('catalogFilters').addEventListener('submit', function(e) {
        e.preventDefault();
        filterTours();
    });

    // Placeholder functions for API integration
    function filterTours() {
        console.log('Filtering tours...');
        // Here you would make an AJAX request to your backend
        // with all the current filter values
    }

    function sortTours(sortValue) {
        console.log('Sorting tours by:', sortValue);
        // Here you would sort the tours based on the selected criteria
    }

    function searchTours(query) {
        console.log('Searching tours:', query);
        // Here you would search tours based on the query
    }

    // Add to cart functionality
    document.querySelectorAll('.btn-book-now').forEach(btn => {
        btn.addEventListener('click', function() {
            // Add booking/cart logic here
            console.log('Booking tour...');

            // Show success message (you can replace this with a proper toast/modal)
            const originalText = this.innerHTML;
            this.innerHTML = '<i class="fas fa-check me-2"></i>Added!';
            this.classList.add('btn-success');

            setTimeout(() => {
                this.innerHTML = originalText;
                this.classList.remove('btn-success');
            }, 2000);
        });
    });

    // Favorites functionality
    document.querySelectorAll('.action-btn').forEach(btn => {
        btn.addEventListener('click', function() {
            const icon = this.querySelector('i');
            if (icon.classList.contains('fa-heart')) {
                // Toggle favorite state
                if (icon.classList.contains('fas')) {
                    icon.classList.remove('fas');
                    icon.classList.add('far');
                    this.style.color = '#333';
                } else {
                    icon.classList.remove('far');
                    icon.classList.add('fas');
                    this.style.color = '#e74c3c';
                }
            }
        });
    });

     // Initialize AOS (Animate On Scroll)
        AOS.init({
            duration: 800,
            once: true
        });


            // Clear filters button
        function clearFilters() {
            document.getElementById('typeFilter').value = '';
            document.getElementById('transferTypeFilter').value = '';
            document.getElementById('hotelTypeFilter').value = '';
            document.getElementById('minPrice').value = '';
            document.getElementById('maxPrice').value = '';
            document.getElementById('searchInput').value = '';
            document.getElementById('sortSelect').value = 'hot';
            document.getElementById('filterForm').submit();
        }

        // Filter button click
        document.querySelectorAll('.btn-filter').forEach(button => {
            button.addEventListener('click', () => {
                const filter = button.getAttribute('data-filter');
                const value = button.getAttribute('data-value');
                document.getElementById(filter + 'Filter').value = value;
                document.getElementById('filterForm').submit();
            });
        });


            // Set initial active states based on current values
            filterButtons.forEach(button => {
                const filterType = button.getAttribute('data-filter');
                const filterValue = button.getAttribute('data-value');
                const hiddenInput = document.getElementById(filterType + 'Filter');

                if (hiddenInput && hiddenInput.value === filterValue) {
                    button.classList.add('active');
                }
            });

            // Clear filters functionality
            document.getElementById('clearFilters').addEventListener('click', function() {
                // Clear all filter inputs
                document.getElementById('searchInput').value = '';
                document.getElementById('minPrice').value = '';
                document.getElementById('maxPrice').value = '';
                document.getElementById('typeFilter').value = '';
                document.getElementById('transferTypeFilter').value = '';
                document.getElementById('hotelTypeFilter').value = '';

                // Remove active classes
                filterButtons.forEach(button => button.classList.remove('active'));

                // Set first button of each group as active (All/Any)
                document.querySelector('.btn-filter[data-value=""]').classList.add('active');

                // Submit form
                document.getElementById('filterForm').submit();
            });

            // Sort dropdown change handler
            document.getElementById('sortSelect').addEventListener('change', function() {
                document.getElementById('filterForm').submit();
            });
        });

        // Shopping cart functionality
        let cartCount = 0;

        function addToCart(tourId) {
            // Simulate adding to cart
            cartCount++;
            updateCartBadge();
            showToast('Тур добавлен в корзину!', 'success');

            // Here you would typically make an AJAX call to add the item to the cart
            console.log('Adding tour ' + tourId + ' to cart');
        }

        function updateCartBadge() {
            const badge = document.getElementById('cartBadge');
            if (badge) {
                badge.textContent = cartCount;
                badge.style.display = cartCount > 0 ? 'flex' : 'none';
            }
        }

        function toggleFavorite(tourId) {
            // Simulate toggling favorite
            showToast('Тур добавлен в избранное!', 'success');

            // Here you would typically make an AJAX call to toggle favorite status
            console.log('Toggling favorite for tour ' + tourId);
        }

        function shareTour(tourId) {
            // Simulate sharing functionality
            if (navigator.share) {
                navigator.share({
                    title: 'TravelMax - Отличный тур!',
                    text: 'Посмотрите на этот потрясающий тур!',
                    url: window.location.href + '/tour/' + tourId
                });
            } else {
                // Fallback for browsers that don't support Web Share API
                const url = window.location.href + '/tour/' + tourId;
                navigator.clipboard.writeText(url).then(() => {
                    showToast('Ссылка скопирована в буфер обмена!', 'success');
                });
            }
        }

        function changePageSize(size) {
            const form = document.getElementById('filterForm');
            const sizeInput = form.querySelector('input[name="size"]');
            if (sizeInput) {
                sizeInput.value = size;
            } else {
                const newInput = document.createElement('input');
                newInput.type = 'hidden';
                newInput.name = 'size';
                newInput.value = size;
                form.appendChild(newInput);
            }
            form.submit();
        }

        // Toast notification system
        function showToast(message, type = 'success') {
            const toastContainer = document.getElementById('toastContainer');
            const toastId = 'toast-' + Date.now();

            const toastHTML = `
                <div class="toast ${type === 'success' ? 'toast-success' : 'toast-error'}" role="alert" id="${toastId}">
                    <div class="toast-header">
                        <i class="fas fa-${type === 'success' ? 'check-circle text-success' : 'exclamation-circle text-danger'} me-2"></i>
                        <strong class="me-auto">${type === 'success' ? 'Успешно' : 'Ошибка'}</strong>
                        <button type="button" class="btn-close" data-bs-dismiss="toast"></button>
                    </div>
                    <div class="toast-body">
                        ${message}
                    </div>
                </div>
            `;

            toastContainer.insertAdjacentHTML('beforeend', toastHTML);

            const toastElement = document.getElementById(toastId);
            const toast = new bootstrap.Toast(toastElement, {
                autohide: true,
                delay: 3000
            });

            toast.show();

            // Remove toast from DOM after it's hidden
            toastElement.addEventListener('hidden.bs.toast', function() {
                this.remove();
            });
        }

        // Smooth scrolling for anchor links
        document.querySelectorAll('a[href^="#"]').forEach(anchor => {
            anchor.addEventListener('click', function (e) {
                e.preventDefault();
                const target = document.querySelector(this.getAttribute('href'));
                if (target) {
                    target.scrollIntoView({
                        behavior: 'smooth',
                        block: 'start'
                    });
                }
            });
        });

        // Navbar scroll effect
        window.addEventListener('scroll', function() {
            const navbar = document.querySelector('.navbar');
            if (window.scrollY > 50) {
                navbar.style.background = 'rgba(255, 255, 255, 0.98)';
                navbar.style.boxShadow = '0 2px 25px rgba(0, 0, 0, 0.15)';
            } else {
                navbar.style.background = 'rgba(255, 255, 255, 0.95)';
                navbar.style.boxShadow = '0 2px 20px rgba(0, 0, 0, 0.1)';
            }
        });

        // Search input enhancement
        const searchInput = document.getElementById('searchInput');
        if (searchInput) {
            let searchTimeout;

            searchInput.addEventListener('input', function() {
                clearTimeout(searchTimeout);

                // Add visual feedback while typing
                this.style.borderColor = '#667eea';

                // Reset border color after typing stops
                searchTimeout = setTimeout(() => {
                    this.style.borderColor = '';
                }, 1000);
            });
        }

        // Price range inputs enhancement
        const minPriceInput = document.getElementById('minPrice');
        const maxPriceInput = document.getElementById('maxPrice');

        if (minPriceInput && maxPriceInput) {
            [minPriceInput, maxPriceInput].forEach(input => {
                input.addEventListener('input', function() {
                    // Ensure min price is not greater than max price
                    const minVal = parseInt(minPriceInput.value) || 0;
                    const maxVal = parseInt(maxPriceInput.value) || Infinity;

                    if (minVal > maxVal && maxVal > 0) {
                        this.style.borderColor = '#dc3545';
                        setTimeout(() => {
                            this.style.borderColor = '';
                        }, 2000);
                    }
                });
            });
        }

        // Add loading state for form submissions
        const filterForm = document.getElementById('filterForm');
        if (filterForm) {
            filterForm.addEventListener('submit', function() {
                const submitBtn = this.querySelector('button[type="submit"]');
                if (submitBtn) {
                    submitBtn.innerHTML = '<i class="fas fa-spinner fa-spin me-2"></i>Поиск...';
                    submitBtn.disabled = true;
                }
            });
        }

        // Initialize cart badge
        document.addEventListener('DOMContentLoaded', function() {
            updateCartBadge();
        });

        // Add keyboard shortcuts
        document.addEventListener('keydown', function(e) {
            // Ctrl+K to focus search
            if (e.ctrlKey && e.key === 'k') {
                e.preventDefault();
                const searchInput = document.getElementById('searchInput');
                if (searchInput) {
                    searchInput.focus();
                }
            }

            // Escape to clear search
            if (e.key === 'Escape') {
                const searchInput = document.getElementById('searchInput');
                if (searchInput && document.activeElement === searchInput) {
                    searchInput.value = '';
                    searchInput.blur();
                }
            }
        });

        // Add touch gestures for mobile
        let touchStartX = 0;
        let touchStartY = 0;

        document.addEventListener('touchstart', function(e) {
            touchStartX = e.touches[0].clientX;
            touchStartY = e.touches[0].clientY;
        }, { passive: true });

        document.addEventListener('touchmove', function(e) {
            if (!touchStartX || !touchStartY) {
                return;
            }

            const touchEndX = e.touches[0].clientX;
            const touchEndY = e.touches[0].clientY;

            const deltaX = touchStartX - touchEndX;
            const deltaY = touchStartY - touchEndY;

            // Swipe right to left (next page)
            if (Math.abs(deltaX) > Math.abs(deltaY) && deltaX > 50) {
                // Implement swipe to next page functionality
                console.log('Swipe left detected');
            }

            // Swipe left to right (previous page)
            if (Math.abs(deltaX) > Math.abs(deltaY) && deltaX < -50) {
                // Implement swipe to previous page functionality
                console.log('Swipe right detected');
            }
        }, { passive: true });

        // Reset touch coordinates
        document.addEventListener('touchend', function() {
            touchStartX = 0;
            touchStartY = 0;
        }, { passive: true });

        // Performance optimization: Lazy load images
        const imageObserver = new IntersectionObserver((entries, observer) => {
            entries.forEach(entry => {
                if (entry.isIntersecting) {
                    const img = entry.target;
                    // Lazy load background images for tour cards
                    if (img.classList.contains('tour-image')) {
                        // Image is already loaded via CSS, so we just observe for animations
                        img.style.opacity = '1';
                    }
                    observer.unobserve(img);
                }
            });
        });

        // Observe all tour images
        document.querySelectorAll('.tour-image').forEach(img => {
            imageObserver.observe(img);
        });


        function viewTour(tourId) {
        window.location.href = `/tour/${tourId}`;
    }

    function addToCart(tourId) {
        // AJAX запрос для добавления в корзину
        fetch('/api/cart/add', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'X-Requested-With': 'XMLHttpRequest'
            },
            body: JSON.stringify({ tourId: tourId })
        })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                showToast('Tour added to cart!', 'success');
                updateCartBadge();
            } else {
                showToast(data.message || 'Error adding to cart', 'error');
            }
        })
        .catch(error => {
            console.error('Error:', error);
            showToast('Error adding to cart', 'error');
        });
    }

    function toggleFavorite(tourId) {
        // AJAX запрос для добавления/удаления из избранного
        fetch('/api/favorites/toggle', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'X-Requested-With': 'XMLHttpRequest'
            },
            body: JSON.stringify({ tourId: tourId })
        })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                showToast(data.added ? 'Added to favorites!' : 'Removed from favorites!', 'success');
                // Обновить иконку
                const heartIcon = event.target.closest('button').querySelector('i');
                heartIcon.classList.toggle('fas');
                heartIcon.classList.toggle('far');
            } else {
                showToast(data.message || 'Error updating favorites', 'error');
            }
        })
        .catch(error => {
            console.error('Error:', error);
            showToast('Error updating favorites', 'error');
        });
    }

    function shareTour(tourId) {
        const url = window.location.origin + `/tour/${tourId}`;

        if (navigator.share) {
            navigator.share({
                title: 'Check out this amazing tour!',
                text: 'Found this great tour on TravelMax',
                url: url
            });
        } else {
            // Копировать в буфер обмена
            navigator.clipboard.writeText(url).then(() => {
                showToast('Link copied to clipboard!', 'success');
            }).catch(() => {
                showToast('Unable to copy link', 'error');
            });
        }
    }

    const submenus = document.querySelectorAll('.dropdown-submenu');

        submenus.forEach(submenu => {
            // Добавляем обработчик события "mouseenter" (наведение)
            submenu.addEventListener('mouseenter', function() {
                // Ищем выпадающее меню внутри текущего элемента
                const dropdownMenu = this.querySelector('.dropdown-menu');
                if (dropdownMenu) {
                    // Добавляем классы 'show' и 'd-block' для отображения меню
                    dropdownMenu.classList.add('show', 'd-block');
                    // Добавляем 'aria-expanded="true"' для доступности
                    this.querySelector('.dropdown-toggle').setAttribute('aria-expanded', 'true');
                }
            });

            // Добавляем обработчик события "mouseleave" (уход курсора)
            submenu.addEventListener('mouseleave', function() {
                // Ищем выпадающее меню внутри текущего элемента
                const dropdownMenu = this.querySelector('.dropdown-menu');
                if (dropdownMenu) {
                    // Убираем классы 'show' и 'd-block' для скрытия меню
                    dropdownMenu.classList.remove('show', 'd-block');
                    // Устанавливаем 'aria-expanded="false"'
                    this.querySelector('.dropdown-toggle').setAttribute('aria-expanded', 'false');
                }
            });
        });
    document.addEventListener('DOMContentLoaded', function() {
        const submenus = document.querySelectorAll('.dropdown-submenu');

        submenus.forEach(submenu => {
            submenu.addEventListener('mouseenter', function() {
                const dropdownMenu = this.querySelector('.dropdown-menu');
                if (dropdownMenu) {
                    dropdownMenu.classList.add('show', 'd-block');
                    this.querySelector('.dropdown-toggle').setAttribute('aria-expanded', 'true');
                }
            });

            submenu.addEventListener('mouseleave', function() {
                const dropdownMenu = this.querySelector('.dropdown-menu');
                if (dropdownMenu) {
                    dropdownMenu.classList.remove('show', 'd-block');
                    this.querySelector('.dropdown-toggle').setAttribute('aria-expanded', 'false');
                }
            });
        });
    });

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