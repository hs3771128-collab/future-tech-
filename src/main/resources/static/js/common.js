
// ============================================
// MOBILE SIDEBAR TOGGLE
// ============================================
function initMobileSidebar() {
    const sidebar = document.querySelector('.sidebar');
    const overlay = document.querySelector('.sidebar-overlay');
    const toggle = document.querySelector('.sidebar-toggle');
    
    if (!sidebar || !toggle) return;
    
    // Create overlay if it doesn't exist
    if (!overlay) {
        const newOverlay = document.createElement('div');
        newOverlay.className = 'sidebar-overlay';
        document.body.appendChild(newOverlay);
    }
    
    // Toggle sidebar
    toggle.addEventListener('click', function() {
        sidebar.classList.toggle('open');
        document.querySelector('.sidebar-overlay').classList.toggle('active');
        
        // Update ARIA
        const isOpen = sidebar.classList.contains('open');
        toggle.setAttribute('aria-expanded', isOpen);
        sidebar.setAttribute('aria-hidden', !isOpen);
    });
    
    // Close on overlay click
    document.addEventListener('click', function(e) {
        if (e.target.classList.contains('sidebar-overlay')) {
            sidebar.classList.remove('open');
            document.querySelector('.sidebar-overlay').classList.remove('active');
            toggle.setAttribute('aria-expanded', 'false');
            sidebar.setAttribute('aria-hidden', 'true');
        }
    });
    
    // Close on escape key
    document.addEventListener('keydown', function(e) {
        if (e.key === 'Escape' && sidebar.classList.contains('open')) {
            sidebar.classList.remove('open');
            document.querySelector('.sidebar-overlay').classList.remove('active');
            toggle.setAttribute('aria-expanded', 'false');
            sidebar.setAttribute('aria-hidden', 'true');
        }
    });
}

// ============================================
// TOAST NOTIFICATIONS
// ============================================
function showToast(message, type = 'success', duration = 3000) {
    const container = document.getElementById('toastContainer') || createToastContainer();
    
    const toast = document.createElement('div');
    toast.className = `toast-custom ${type}`;
    toast.setAttribute('role', 'alert');
    toast.setAttribute('aria-live', 'polite');
    
    const icon = getToastIcon(type);
    toast.innerHTML = `
        <i class="fas fa-${icon}" style="color: var(--color-${type})"></i>
        <span>${message}</span>
        <button class="btn-icon" onclick="this.parentElement.remove()" aria-label="Close notification">
            <i class="fas fa-times"></i>
        </button>
    `;
    
    container.appendChild(toast);
    
    // Auto remove
    setTimeout(() => {
        toast.style.animation = 'slideOut 0.3s ease';
        setTimeout(() => toast.remove(), 300);
    }, duration);
}

function createToastContainer() {
    const container = document.createElement('div');
    container.id = 'toastContainer';
    container.className = 'toast-container';
    document.body.appendChild(container);
    return container;
}

function getToastIcon(type) {
    const icons = {
        success: 'check-circle',
        error: 'exclamation-circle',
        warning: 'exclamation-triangle',
        info: 'info-circle'
    };
    return icons[type] || 'info-circle';
}

// ============================================
// CONFIRMATION DIALOG
// ============================================
function confirmAction(message, onConfirm, onCancel) {
    const modal = document.createElement('div');
    modal.className = 'modal fade';
    modal.setAttribute('tabindex', '-1');
    modal.setAttribute('role', 'dialog');
    modal.setAttribute('aria-labelledby', 'confirmModalLabel');
    modal.setAttribute('aria-modal', 'true');
    
    modal.innerHTML = `
        <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content" style="border-radius: var(--radius-lg);">
                <div class="modal-header border-0">
                    <h5 class="modal-title" id="confirmModalLabel">Confirm Action</h5>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body">
                    <p>${message}</p>
                </div>
                <div class="modal-footer border-0">
                    <button type="button" class="btn-secondary-custom" data-bs-dismiss="modal">Cancel</button>
                    <button type="button" class="btn-primary-custom" id="confirmBtn">Confirm</button>
                </div>
            </div>
        </div>
    `;
    
    document.body.appendChild(modal);
    
    const bsModal = new bootstrap.Modal(modal);
    bsModal.show();
    
    document.getElementById('confirmBtn').addEventListener('click', function() {
        if (onConfirm) onConfirm();
        bsModal.hide();
    });
    
    modal.addEventListener('hidden.bs.modal', function() {
        if (onCancel) onCancel();
        modal.remove();
    });
}

// ============================================
// LOADING STATE
// ============================================
function setLoadingState(button, isLoading) {
    if (isLoading) {
        button.disabled = true;
        button.dataset.originalText = button.innerHTML;
        button.innerHTML = `
            <span class="loading-spinner"></span>
            <span class="ms-2">Loading...</span>
        `;
    } else {
        button.disabled = false;
        button.innerHTML = button.dataset.originalText || button.innerHTML;
    }
}

// ============================================
// FORM VALIDATION
// ============================================
function validateForm(formId) {
    const form = document.getElementById(formId);
    if (!form) return false;
    
    let isValid = true;
    const inputs = form.querySelectorAll('input[required], select[required], textarea[required]');
    
    inputs.forEach(input => {
        if (!input.value.trim()) {
            showFieldError(input, 'This field is required');
            isValid = false;
        } else {
            clearFieldError(input);
        }
    });
    
    return isValid;
}

function showFieldError(input, message) {
    input.classList.add('error');
    
    // Remove existing error
    const existingError = input.parentElement.querySelector('.form-error');
    if (existingError) existingError.remove();
    
    // Add new error
    const error = document.createElement('div');
    error.className = 'form-error';
    error.setAttribute('role', 'alert');
    error.innerHTML = `<i class="fas fa-exclamation-circle"></i> ${message}`;
    input.parentElement.appendChild(error);
    
    // Set ARIA
    input.setAttribute('aria-invalid', 'true');
    input.setAttribute('aria-describedby', `${input.id}-error`);
    error.id = `${input.id}-error`;
}

function clearFieldError(input) {
    input.classList.remove('error');
    const error = input.parentElement.querySelector('.form-error');
    if (error) error.remove();
    input.removeAttribute('aria-invalid');
    input.removeAttribute('aria-describedby');
}

// ============================================
// API HELPER
// ============================================
async function apiCall(url, options = {}) {
    try {
        const response = await fetch(url, {
            headers: {
                'Content-Type': 'application/json',
                ...options.headers
            },
            ...options
        });
        
        const data = await response.json();
        
        if (!response.ok) {
            throw new Error(data.message || 'An error occurred');
        }
        
        return data;
    } catch (error) {
        console.error('API Error:', error);
        showToast(error.message || 'An error occurred', 'error');
        throw error;
    }
}

// ============================================
// CURRENCY FORMATTER
// ============================================
function formatCurrency(amount, currency = 'PKR') {
    if (currency === 'PKR') {
        return `PKR ${parseFloat(amount).toLocaleString('en-PK', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
    }
    return `${currency} ${parseFloat(amount).toFixed(2)}`;
}

// ============================================
// DATE FORMATTER
// ============================================
function formatDate(dateString, format = 'short') {
    const date = new Date(dateString);
    
    if (format === 'short') {
        return date.toLocaleDateString('en-US', { year: 'numeric', month: 'short', day: 'numeric' });
    } else if (format === 'long') {
        return date.toLocaleDateString('en-US', { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' });
    } else if (format === 'time') {
        return date.toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit' });
    }
    
    return date.toLocaleDateString();
}

// ============================================
// DEBOUNCE UTILITY
// ============================================
function debounce(func, wait) {
    let timeout;
    return function executedFunction(...args) {
        const later = () => {
            clearTimeout(timeout);
            func(...args);
        };
        clearTimeout(timeout);
        timeout = setTimeout(later, wait);
    };
}

// ============================================
// EMPTY STATE
// ============================================
function showEmptyState(container, message, icon = 'inbox') {
    container.innerHTML = `
        <div class="empty-state text-center py-5">
            <i class="fas fa-${icon}" style="font-size: 4rem; color: var(--color-gray-300); margin-bottom: 1rem;"></i>
            <p style="color: var(--color-gray-500); font-size: 1.1rem;">${message}</p>
        </div>
    `;
}

// ============================================
// KEYBOARD NAVIGATION
// ============================================
function initKeyboardNavigation() {
    // Add keyboard support for custom elements
    document.querySelectorAll('[role="button"]:not(button)').forEach(element => {
        element.setAttribute('tabindex', '0');
        element.addEventListener('keydown', function(e) {
            if (e.key === 'Enter' || e.key === ' ') {
                e.preventDefault();
                element.click();
            }
        });
    });
}

// ============================================
// ERROR / EMPTY STATE
// ============================================
function showErrorState(containerId, message) {
    var container = document.getElementById(containerId);
    if (!container) return;
    container.innerHTML = '<div class="empty-state" role="alert"><i class="fas fa-exclamation-triangle" aria-hidden="true"></i><p>' + (message || 'An error occurred while loading data.') + '</p><button class="btn btn-primary-custom" onclick="location.reload()">Retry</button></div>';
}

// ============================================
// GLOBAL FORM VALIDATION
// ============================================
function initFormValidation() {
    // Capture-phase interceptor: validates form before inline onclick fires
    document.addEventListener('click', function(e) {
        var btn = e.target.closest('.modal .btn-primary-custom, .modal .btn-primary');
        if (!btn) return;
        var onclick = btn.getAttribute('onclick');
        if (!onclick || onclick.toLowerCase().indexOf('save') === -1) return;
        var modal = btn.closest('.modal');
        if (!modal) return;
        var form = modal.querySelector('form');
        if (!form || !form.id) return;
        if (!validateForm(form.id)) {
            e.stopImmediatePropagation();
        }
    }, true);

    document.addEventListener('keydown', function(e) {
        if (e.key !== 'Enter') return;
        var target = e.target;
        if (target.tagName !== 'INPUT' && target.tagName !== 'SELECT' && target.tagName !== 'TEXTAREA') return;
        var form = target.closest('form');
        if (!form) return;
        var btn = form.querySelector('.btn-primary-custom, .btn-primary');
        if (!btn) return;
        var onclick = btn.getAttribute('onclick');
        if (!onclick || onclick.toLowerCase().indexOf('save') === -1) return;
        if (!form.id) return;
        if (!validateForm(form.id)) {
            e.preventDefault();
        }
    });
}

// ============================================
// INITIALIZE ON DOM READY
// ============================================
document.addEventListener('DOMContentLoaded', function() {
    initMobileSidebar();
    initKeyboardNavigation();
    initFormValidation();
    initLogoutLinks();
    
    // Add mobile toggle button if sidebar exists and button doesn't
    const sidebar = document.querySelector('.sidebar');
    if (sidebar && !document.querySelector('.sidebar-toggle')) {
        const toggle = document.createElement('button');
        toggle.className = 'sidebar-toggle';
        toggle.setAttribute('aria-label', 'Toggle navigation menu');
        toggle.setAttribute('aria-expanded', 'false');
        toggle.innerHTML = '<i class="fas fa-bars"></i>';
        document.body.appendChild(toggle);
        
        // Re-init after adding button
        initMobileSidebar();
    }
    
    // Add overlay if it doesn't exist
    if (sidebar && !document.querySelector('.sidebar-overlay')) {
        const overlay = document.createElement('div');
        overlay.className = 'sidebar-overlay';
        document.body.appendChild(overlay);
    }
});

// ============================================
// TABLE PAGINATION
// ============================================
var _paginationCallbacks = {};
function paginateTable(data, page, pageSize) {
    var start = (page - 1) * pageSize;
    return data.slice(start, start + pageSize);
}
function renderPagination(containerId, totalItems, currentPage, pageSize, onPageChange) {
    var container = document.getElementById(containerId);
    if (!container) return;
    var totalPages = Math.ceil(totalItems / pageSize);
    if (totalPages <= 1) { container.innerHTML = ''; return; }
    var id = '_pg_' + containerId;
    _paginationCallbacks[id] = onPageChange;
    var h = '<nav aria-label="Table pagination"><ul class="pagination pagination-sm justify-content-center mb-0" style="gap:0.25rem">';
    h += '<li class="page-item' + (currentPage === 1 ? ' disabled' : '') + '"><button class="page-link" onclick="_paginationCallbacks[\'' + id + '\'](' + (currentPage - 1) + ')"' + (currentPage === 1 ? ' disabled' : '') + ' aria-label="Previous page"><i class="fas fa-chevron-left"></i></button></li>';
    for (var i = Math.max(1, currentPage - 2); i <= Math.min(totalPages, currentPage + 2); i++) {
        h += '<li class="page-item' + (i === currentPage ? ' active' : '') + '"><button class="page-link" onclick="_paginationCallbacks[\'' + id + '\'](' + i + ')">' + i + '</button></li>';
    }
    h += '<li class="page-item' + (currentPage === totalPages ? ' disabled' : '') + '"><button class="page-link" onclick="_paginationCallbacks[\'' + id + '\'](' + (currentPage + 1) + ')"' + (currentPage === totalPages ? ' disabled' : '') + ' aria-label="Next page"><i class="fas fa-chevron-right"></i></button></li>';
    h += '</ul></nav>';
    container.innerHTML = h;
}

// ============================================
// TABLE SORT
// ============================================
function sortTableData(data, key, direction, type) {
    return [...data].sort(function(a, b) {
        var valA = a[key], valB = b[key];
        if (type === 'number') {
            valA = parseFloat(valA) || 0;
            valB = parseFloat(valB) || 0;
        } else {
            valA = String(valA || '').toLowerCase();
            valB = String(valB || '').toLowerCase();
        }
        if (valA < valB) return direction === 'asc' ? -1 : 1;
        if (valA > valB) return direction === 'asc' ? 1 : -1;
        return 0;
    });
}

function toggleSort(column, key, type) {
    if (!window._sortState) window._sortState = {};
    var state = window._sortState[column] || { key: key, direction: 'asc' };
    state.direction = state.direction === 'asc' ? 'desc' : 'asc';
    state.key = key;
    window._sortState[column] = state;
    return state;
}

// ============================================
// UUID FORMATTER
// ============================================
/**
 * Formats a 32-character UUID string (without hyphens) to standard UUID format with hyphens
 * Example: "BFA6521A23A549ECB675A26D4A2683C7" -> "BFA6521A-23A5-49EC-B675-A26D4A2683C7"
 * @param {string} uuid - UUID string with or without hyphens
 * @returns {string} - Formatted UUID with hyphens, or original if already formatted or invalid
 */
function formatUUID(uuid) {
    if (!uuid) return uuid;
    
    // Remove any existing hyphens
    const cleanUuid = uuid.replace(/-/g, '');
    
    // Check if it's a valid 32-character hex string
    if (cleanUuid.length !== 32 || !/^[0-9A-Fa-f]{32}$/.test(cleanUuid)) {
        return uuid; // Return original if not valid
    }
    
    // Format: XXXXXXXX-XXXX-XXXX-XXXX-XXXXXXXXXXXX
    return `${cleanUuid.substring(0, 8)}-${cleanUuid.substring(8, 12)}-${cleanUuid.substring(12, 16)}-${cleanUuid.substring(16, 20)}-${cleanUuid.substring(20, 32)}`;
}

// ============================================
// EXPORT FOR USE IN OTHER SCRIPTS
// ============================================
window.FutureTech = {
    showToast: showToast,
    confirmAction: confirmAction,
    setLoadingState: setLoadingState,
    validateForm: validateForm,
    showFieldError: showFieldError,
    clearFieldError: clearFieldError,
    apiCall: apiCall,
    formatCurrency: formatCurrency,
    formatDate: formatDate,
    debounce: debounce,
    showEmptyState: showEmptyState,
    showErrorState: showErrorState,
    formatUUID: formatUUID,
    paginateTable: paginateTable,
    renderPagination: renderPagination,
    sortTableData: sortTableData,
    toggleSort: toggleSort
};


// ============================================
// LOGOUT FUNCTIONALITY (CSRF-SAFE)
// ============================================
function handleLogout(event) {
    if (event) {
        event.preventDefault();
    }
    
    // Create a hidden form for POST logout
    const form = document.createElement('form');
    form.method = 'POST';
    form.action = '/logout';
    form.style.display = 'none';
    
    // Add CSRF token if available (for non-API endpoints)
    const csrfToken = document.querySelector('meta[name="_csrf"]');
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]');
    
    if (csrfToken && csrfHeader) {
        const input = document.createElement('input');
        input.type = 'hidden';
        input.name = csrfToken.getAttribute('content');
        input.value = csrfHeader.getAttribute('content');
        form.appendChild(input);
    }
    
    document.body.appendChild(form);
    form.submit();
}

function initLogoutLinks() {
    document.querySelectorAll('a[href*="/logout"]').forEach(function(link) {
        link.addEventListener('click', handleLogout);
    });
}
