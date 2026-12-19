/**
 * Calcura - Premium Calculator Application
 * Advanced scientific calculator with premium UX/UI
 */

// ==========================================================================
// State Management
// ==========================================================================

const State = {
  // Display values
  currentInput: '0',
  previousInput: '',
  expression: '',
  result: null,

  // Calculation state
  operator: null,
  waitingForOperand: false,
  angleMode: 'DEG', // DEG, RAD, GRAD
  memory: 0,

  // History
  history: [],

  // UI State
  theme: 'light', // light, dark
  historyOpen: false,
  shortcutsOpen: false,

  // Animation
  isAnimating: false
};

// ==========================================================================
// DOM Elements Cache
// ==========================================================================

const Elements = {};

// ==========================================================================
// Constants
// ==========================================================================

const OPERATORS = {
  add: '+',
  subtract: '−',
  multiply: '×',
  divide: '÷',
  power: '^',
  modulo: '%'
};

const OPERATOR_ACTIONS = {
  add: (a, b) => a + b,
  subtract: (a, b) => a - b,
  multiply: (a, b) => a * b,
  divide: (a, b) => b !== 0 ? a / b : throwError('Division by zero'),
  power: (a, b) => Math.pow(a, b),
  modulo: (a, b) => a % b
};

const SCIENTIFIC_FUNCTIONS = {
  sin: (x) => Math.sin(toRadians(x)),
  cos: (x) => Math.cos(toRadians(x)),
  tan: (x) => Math.tan(toRadians(x)),
  asin: (x) => toDegrees(Math.asin(x)),
  acos: (x) => toDegrees(Math.acos(x)),
  atan: (x) => toDegrees(Math.atan(x)),
  log: (x) => Math.log10(x),
  ln: (x) => Math.log(x),
  sqrt: (x) => Math.sqrt(x),
  pow: (x, y) => Math.pow(x, y),
  factorial: (x) => factorial(x),
  percent: (x) => x / 100,
  reciprocal: (x) => 1 / x,
  square: (x) => x * x,
  cube: (x) => x * x * x,
  pow10: (x) => Math.pow(10, x),
  pi: () => Math.PI,
  e: () => Math.E
};

const KEYBOARD_MAP = {
  // Numbers
  '0': '0', '1': '1', '2': '2', '3': '3', '4': '4',
  '5': '5', '6': '6', '7': '7', '8': '8', '9': '9',
  '00': '00',
  // Operators
  '+': 'add', '-': 'subtract', '*': 'multiply', '/': 'divide',
  '^': 'pow', '%': 'percent',
  // Actions
  'Enter': 'equals', '=': 'equals',
  'Escape': 'clear', 'Delete': 'clear',
  'Backspace': 'backspace',
  // Parentheses
  '(': '(', ')': ')',
  // Scientific
  's': 'sin', 'c': 'cos', 't': 'tan',
  'l': 'log', 'n': 'ln', 'r': 'sqrt',
  'p': 'pi', 'e': 'e', '!': 'factorial',
  // UI
  'h': 'toggleHistory', '?': 'toggleShortcuts'
};

// ==========================================================================
// Initialization
// ==========================================================================

document.addEventListener('DOMContentLoaded', initializeApp);

function initializeApp() {
  cacheElements();
  loadPersistedState();
  applyTheme();
  bindEvents();
  renderDisplay();
  createParticles();
  setupIntersectionObserver();
  announceReady();
}

function cacheElements() {
  Elements.calculatorCard = document.getElementById('calculatorCard');
  Elements.expressionDisplay = document.getElementById('expressionDisplay');
  Elements.resultDisplay = document.getElementById('resultDisplay');
  Elements.memoryIndicator = document.getElementById('memoryIndicator');
  Elements.angleMode = document.getElementById('angleMode');
  Elements.calcStatus = document.getElementById('calcStatus');
  Elements.keypadGrid = document.getElementById('keypadGrid');
  Elements.functionBar = document.getElementById('functionBar');
  Elements.historyPanel = document.getElementById('historyPanel');
  Elements.historyList = document.getElementById('historyList');
  Elements.historyClear = document.getElementById('historyClear');
  Elements.fabHistory = document.getElementById('fabHistory');
  Elements.historyBadge = document.getElementById('historyBadge');
  Elements.themeToggle = document.getElementById('themeToggle');
  Elements.toastContainer = document.getElementById('toastContainer');
  Elements.shortcutsHint = document.getElementById('shortcutsHint');
  Elements.shortcutsModal = document.getElementById('shortcutsModal');
  Elements.shortcutsClose = document.getElementById('shortcutsClose');
}

// ==========================================================================
// Persistence
// ==========================================================================

function loadPersistedState() {
  try {
    const saved = localStorage.getItem('calcura-state');
    if (saved) {
      const parsed = JSON.parse(saved);
      State.theme = parsed.theme || 'light';
      State.angleMode = parsed.angleMode || 'DEG';
      State.memory = parsed.memory || 0;
      State.history = parsed.history || [];
    }
  } catch (e) {
    console.warn('Failed to load persisted state:', e);
  }
}

function persistState() {
  try {
    const toSave = {
      theme: State.theme,
      angleMode: State.angleMode,
      memory: State.memory,
      history: State.history.slice(-100) // Keep last 100
    };
    localStorage.setItem('calcura-state', JSON.stringify(toSave));
  } catch (e) {
    console.warn('Failed to persist state:', e);
  }
}

// ==========================================================================
// Theme Management
// ==========================================================================

function applyTheme() {
  document.documentElement.setAttribute('data-theme', State.theme);
  Elements.themeToggle.setAttribute('aria-label', State.theme === 'light' ? 'Switch to dark mode' : 'Switch to light mode');
}

function toggleTheme() {
  State.theme = State.theme === 'light' ? 'dark' : 'light';
  applyTheme();
  persistState();
  showToast(State.theme === 'dark' ? 'Dark mode enabled' : 'Light mode enabled', 'info');
}

// ==========================================================================
// Event Binding
// ==========================================================================

function bindEvents() {
  // Keypad clicks (event delegation)
  Elements.keypadGrid.addEventListener('click', handleKeypadClick);
  Elements.keypadGrid.addEventListener('mousedown', handleKeyDown);
  Elements.keypadGrid.addEventListener('mouseup', handleKeyUp);
  Elements.keypadGrid.addEventListener('mouseleave', handleKeyUp);

  // Function bar clicks
  Elements.functionBar.addEventListener('click', handleFunctionClick);

  // Theme toggle
  Elements.themeToggle.addEventListener('click', toggleTheme);

  // History
  Elements.fabHistory.addEventListener('click', toggleHistory);
  Elements.historyClear.addEventListener('click', clearHistory);

  // Shortcuts
  Elements.shortcutsHint.addEventListener('click', toggleShortcuts);
  Elements.shortcutsClose.addEventListener('click', closeShortcuts);
  Elements.shortcutsModal.addEventListener('click', (e) => {
    if (e.target === Elements.shortcutsModal || e.target.classList.contains('modal-backdrop')) {
      closeShortcuts();
    }
  });

  // Keyboard
  document.addEventListener('keydown', handleKeyboard);

  // Display click for copy
  Elements.resultDisplay.addEventListener('click', copyResult);
  Elements.expressionDisplay.addEventListener('click', copyExpression);

  // Prevent context menu on calculator
  Elements.calculatorCard.addEventListener('contextmenu', (e) => e.preventDefault());

  // Touch support for keys
  Elements.keypadGrid.addEventListener('touchstart', handleTouchStart, { passive: true });
  Elements.keypadGrid.addEventListener('touchend', handleTouchEnd);
}

// ==========================================================================
// Input Handling
// ==========================================================================

function handleKeypadClick(event) {
  const key = event.target.closest('.key');
  if (!key) return;

  const action = key.dataset.action;
  const value = key.dataset.value;

  triggerKeyAnimation(key);

  if (value !== undefined) {
    inputNumber(value);
  } else if (action) {
    handleAction(action);
  }
}

function handleFunctionClick(event) {
  const btn = event.target.closest('.func-btn');
  if (!btn) return;

  const func = btn.dataset.func;
  if (func) {
    triggerKeyAnimation(btn);
    handleScientificFunction(func);
  }
}

function handleAction(action) {
  switch (action) {
    case 'clear':
      clearAll();
      break;
    case 'clear-entry':
      clearEntry();
      break;
    case 'backspace':
      backspace();
      break;
    case 'add':
    case 'subtract':
    case 'multiply':
    case 'divide':
    case 'power':
      setOperator(action);
      break;
    case 'equals':
      calculate();
      break;
    case 'mc':
      memoryClear();
      break;
    case 'mr':
      memoryRecall();
      break;
    case 'm+':
      memoryAdd();
      break;
    case 'm-':
      memorySubtract();
      break;
    case 'sin':
    case 'cos':
    case 'tan':
    case 'asin':
    case 'acos':
    case 'atan':
    case 'log':
    case 'ln':
    case 'sqrt':
    case 'factorial':
    case 'percent':
    case 'reciprocal':
    case 'square':
    case 'cube':
    case 'pow10':
    case 'pi':
    case 'e':
      handleScientificFunction(action);
      break;
    default:
      console.warn('Unknown action:', action);
  }
}

function handleScientificFunction(func) {
  const current = parseFloat(State.currentInput);

  if (['pi', 'e'].includes(func)) {
    State.currentInput = String(SCIENTIFIC_FUNCTIONS[func]());
    State.waitingForOperand = true;
  } else if (func === 'pow') {
    // x^y - needs two operands
    if (State.operator && !State.waitingForOperand) {
      calculate();
    }
    setOperator('power');
    return;
  } else if (func === 'factorial') {
    const result = SCIENTIFIC_FUNCTIONS.factorial(current);
    addToHistory(`${current}!`, result);
    State.currentInput = formatNumber(result);
    State.waitingForOperand = true;
  } else {
    const result = SCIENTIFIC_FUNCTIONS[func](current);
    if (isNaN(result) || !isFinite(result)) {
      showToast('Math error', 'error');
      State.currentInput = 'Error';
      State.waitingForOperand = true;
      setTimeout(clearAll, 1500);
      return;
    }
    const expr = func === 'percent' ? `${current}%` : `${func}(${current})`;
    addToHistory(expr, result);
    State.currentInput = formatNumber(result);
    State.waitingForOperand = true;
  }

  renderDisplay();
  updateStatus('Ready');
}

function inputNumber(num) {
  if (State.waitingForOperand) {
    State.currentInput = num === '.' ? '0.' : num;
    State.waitingForOperand = false;
  } else {
    if (num === '.' && State.currentInput.includes('.')) return;
    if (State.currentInput === '0' && num !== '.') {
      State.currentInput = num;
    } else {
      State.currentInput += num;
    }
  }
  renderDisplay();
}

function setOperator(op) {
  const inputValue = parseFloat(State.currentInput);

  if (State.operator && !State.waitingForOperand) {
    calculate();
  }

  State.previousInput = State.currentInput;
  State.operator = op;
  State.waitingForOperand = true;

  const opSymbol = OPERATORS[op] || op;
  State.expression = `${formatNumber(inputValue)} ${opSymbol} `;
  renderDisplay();
  updateStatus('Operator set');
}

function calculate() {
  if (!State.operator || State.waitingForOperand) return;

  const prev = parseFloat(State.previousInput);
  const current = parseFloat(State.currentInput);

  const action = OPERATOR_ACTIONS[State.operator];
  if (!action) return;

  let result;
  try {
    result = action(prev, current);
    if (!isFinite(result) || isNaN(result)) {
      throw new Error('Invalid result');
    }
  } catch (e) {
    showToast('Calculation error', 'error');
    State.currentInput = 'Error';
    State.waitingForOperand = true;
    renderDisplay();
    setTimeout(clearAll, 1500);
    return;
  }

  const opSymbol = OPERATORS[State.operator] || State.operator;
  const fullExpression = `${State.expression}${formatNumber(current)}`;

  addToHistory(fullExpression, result);

  State.currentInput = formatNumber(result);
  State.result = result;
  State.previousInput = '';
  State.expression = '';
  State.operator = null;
  State.waitingForOperand = true;

  renderDisplay();
  animateResult();
  updateStatus('Calculated');
}

function backspace() {
  if (State.waitingForOperand || State.currentInput === 'Error') return;

  if (State.currentInput.length <= 1 || (State.currentInput.length === 2 && State.currentInput.startsWith('-'))) {
    State.currentInput = '0';
  } else {
    State.currentInput = State.currentInput.slice(0, -1);
  }
  renderDisplay();
}

function clearEntry() {
  State.currentInput = '0';
  renderDisplay();
  updateStatus('Entry cleared');
}

function clearAll() {
  State.currentInput = '0';
  State.previousInput = '';
  State.expression = '';
  State.operator = null;
  State.waitingForOperand = false;
  State.result = null;
  renderDisplay();
  updateStatus('Cleared');
}

// ==========================================================================
// Memory Functions
// ==========================================================================

function memoryClear() {
  State.memory = 0;
  updateMemoryIndicator();
  persistState();
  showToast('Memory cleared', 'info');
}

function memoryRecall() {
  State.currentInput = formatNumber(State.memory);
  State.waitingForOperand = true;
  renderDisplay();
  showToast('Memory recalled', 'info');
}

function memoryAdd() {
  State.memory += parseFloat(State.currentInput) || 0;
  updateMemoryIndicator();
  persistState();
  showToast('Added to memory', 'success');
}

function memorySubtract() {
  State.memory -= parseFloat(State.currentInput) || 0;
  updateMemoryIndicator();
  persistState();
  showToast('Subtracted from memory', 'success');
}

function updateMemoryIndicator() {
  if (State.memory !== 0) {
    Elements.memoryIndicator.hidden = false;
    Elements.memoryIndicator.textContent = `M: ${formatNumber(State.memory)}`;
  } else {
    Elements.memoryIndicator.hidden = true;
  }
}

// ==========================================================================
// History Management
// ==========================================================================

function addToHistory(expression, result) {
  const entry = {
    id: Date.now() + Math.random(),
    expression,
    result: formatNumber(result),
    timestamp: new Date().toISOString()
  };

  State.history.unshift(entry);
  if (State.history.length > 100) State.history.pop();

  persistState();
  renderHistory();
  updateHistoryBadge();
}

function renderHistory() {
  if (State.history.length === 0) {
    Elements.historyList.innerHTML = '<div class="history-empty">No calculations yet</div>';
    return;
  }

  Elements.historyList.innerHTML = State.history.map((entry, index) => `
    <div class="history-item" data-id="${entry.id}" style="animation-delay: ${index * 30}ms" tabindex="0" role="button" aria-label="Use result: ${entry.result}">
      <span class="history-expression">${escapeHtml(entry.expression)}</span>
      <span class="history-result">= ${entry.result}</span>
    </div>
  `).join('');

  // Add click handlers
  Elements.historyList.querySelectorAll('.history-item').forEach(item => {
    item.addEventListener('click', () => useHistoryResult(item.dataset.id));
    item.addEventListener('keydown', (e) => {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        useHistoryResult(item.dataset.id);
      }
    });
  });
}

function useHistoryResult(id) {
  const entry = State.history.find(h => String(h.id) === String(id));
  if (entry) {
    State.currentInput = entry.result;
    State.waitingForOperand = true;
    renderDisplay();
    closeHistory();
    showToast('Result loaded', 'success');
  }
}

function clearHistory() {
  State.history = [];
  persistState();
  renderHistory();
  updateHistoryBadge();
  showToast('History cleared', 'info');
}

function updateHistoryBadge() {
  const count = State.history.length;
  if (count > 0) {
    Elements.historyBadge.textContent = count > 99 ? '99+' : String(count);
    Elements.historyBadge.hidden = false;
  } else {
    Elements.historyBadge.hidden = true;
  }
}

function toggleHistory() {
  State.historyOpen = !State.historyOpen;
  Elements.historyPanel.classList.toggle('open', State.historyOpen);
  Elements.fabHistory.setAttribute('aria-expanded', State.historyOpen);
  Elements.fabHistory.setAttribute('aria-label', State.historyOpen ? 'Close history' : 'Open history');

  if (State.historyOpen) {
    renderHistory();
    Elements.historyList.scrollTop = 0;
  }
}

function closeHistory() {
  State.historyOpen = false;
  Elements.historyPanel.classList.remove('open');
  Elements.fabHistory.setAttribute('aria-expanded', 'false');
  Elements.fabHistory.setAttribute('aria-label', 'Open history');
}

// ==========================================================================
// Shortcuts Modal
// ==========================================================================

function toggleShortcuts() {
  State.shortcutsOpen = !State.shortcutsOpen;
  if (State.shortcutsOpen) {
    Elements.shortcutsModal.showModal();
    Elements.shortcutsClose.focus();
  } else {
    Elements.shortcutsModal.close();
  }
}

function closeShortcuts() {
  State.shortcutsOpen = false;
  Elements.shortcutsModal.close();
}

// ==========================================================================
// Keyboard Handling
// ==========================================================================

function handleKeyboard(event) {
  // Don't interfere with input fields
  if (event.target.isContentEditable || event.target.tagName === 'INPUT') return;

  const key = event.key;

  // Check for shortcuts first
  if (KEYBOARD_MAP[key]) {
    event.preventDefault();
    const action = KEYBOARD_MAP[key];

    if (action === 'toggleHistory') {
      toggleHistory();
      return;
    }
    if (action === 'toggleShortcuts') {
      toggleShortcuts();
      return;
    }

    // Find and animate the corresponding key
    const keyEl = findKeyElement(action);
    if (keyEl) triggerKeyAnimation(keyEl);

    handleAction(action);
  }
}

function findKeyElement(action) {
  // Try data-action first
  let el = Elements.keypadGrid.querySelector(`[data-action="${action}"]`);
  if (el) return el;

  // Try function bar
  el = Elements.functionBar.querySelector(`[data-func="${action}"]`);
  if (el) return el;

  // Special cases
  const actionMap = {
    'add': '[data-action="add"]',
    'subtract': '[data-action="subtract"]',
    'multiply': '[data-action="multiply"]',
    'divide': '[data-action="divide"]',
    'pow': '[data-action="pow"]',
    'percent': '[data-action="percent"]',
    'backspace': '[data-action="backspace"]',
    'clear': '[data-action="clear"]',
    'equals': '[data-action="equals"]'
  };

  if (actionMap[action]) {
    return Elements.keypadGrid.querySelector(actionMap[action]);
  }

  return null;
}

// ==========================================================================
// Touch Handling
// ==========================================================================

let touchKey = null;

function handleTouchStart(event) {
  const key = event.target.closest('.key');
  if (key) {
    touchKey = key;
    key.classList.add('pressing');
  }
}

function handleTouchEnd(event) {
  if (touchKey) {
    touchKey.classList.remove('pressing');
    touchKey = null;
  }
}

function handleKeyDown(event) {
  const key = event.target.closest('.key');
  if (key && event.button === 0) {
    key.classList.add('pressing');
  }
}

function handleKeyUp(event) {
  const key = event.target.closest('.key');
  if (key) {
    key.classList.remove('pressing');
  }
}

// ==========================================================================
// Animation Helpers
// ==========================================================================

function triggerKeyAnimation(element) {
  element.classList.add('ripple');
  element.addEventListener('animationend', () => {
    element.classList.remove('ripple');
  }, { once: true });
}

function animateResult() {
  Elements.resultDisplay.classList.add('counting');
  Elements.resultDisplay.addEventListener('animationend', () => {
    Elements.resultDisplay.classList.remove('counting');
  }, { once: true });
}

// ==========================================================================
// Display Rendering
// ==========================================================================

function renderDisplay() {
  Elements.resultDisplay.textContent = State.currentInput;

  if (State.expression) {
    Elements.expressionDisplay.textContent = State.expression;
  } else if (State.previousInput && State.operator) {
    const opSymbol = OPERATORS[State.operator] || State.operator;
    Elements.expressionDisplay.textContent = `${formatNumber(parseFloat(State.previousInput))} ${opSymbol} `;
  } else {
    Elements.expressionDisplay.textContent = '';
  }

  Elements.angleMode.textContent = State.angleMode;
}

function formatNumber(num) {
  if (num === null || num === undefined || isNaN(num)) return 'Error';
  if (!isFinite(num)) return num > 0 ? '∞' : '-∞';

  // Handle very large/small numbers with scientific notation
  if (Math.abs(num) >= 1e10 || (Math.abs(num) < 1e-6 && num !== 0)) {
    return num.toExponential(6).replace(/\.?0+e/, 'e');
  }

  // Round to avoid floating point artifacts
  const rounded = Math.round(num * 1e12) / 1e12;

  // Format with locale-aware grouping
  return new Intl.NumberFormat(undefined, {
    maximumFractionDigits: 10,
    useGrouping: true
  }).format(rounded);
}

function escapeHtml(text) {
  const div = document.createElement('div');
  div.textContent = text;
  return div.innerHTML;
}

// ==========================================================================
// Copy to Clipboard
// ==========================================================================

async function copyResult() {
  if (State.currentInput !== 'Error' && State.currentInput !== '0') {
    await copyToClipboard(State.currentInput);
    showToast('Result copied', 'success');
  }
}

async function copyExpression() {
  const expr = Elements.expressionDisplay.textContent + State.currentInput;
  if (expr.trim()) {
    await copyToClipboard(expr.trim());
    showToast('Expression copied', 'success');
  }
}

async function copyToClipboard(text) {
  try {
    await navigator.clipboard.writeText(text);
  } catch (e) {
    // Fallback
    const textarea = document.createElement('textarea');
    textarea.value = text;
    document.body.appendChild(textarea);
    textarea.select();
    document.execCommand('copy');
    document.body.removeChild(textarea);
  }
}

// ==========================================================================
// Toast Notifications
// ==========================================================================

function showToast(message, type = 'info') {
  const toast = document.createElement('div');
  toast.className = `toast ${type}`;
  toast.textContent = message;
  toast.setAttribute('role', 'alert');
  toast.setAttribute('aria-live', 'polite');

  Elements.toastContainer.appendChild(toast);

  // Auto remove
  const duration = type === 'error' ? 4000 : 3000;
  setTimeout(() => removeToast(toast), duration);

  // Click to dismiss
  toast.addEventListener('click', () => removeToast(toast));
}

function removeToast(toast) {
  if (toast.classList.contains('removing')) return;
  toast.classList.add('removing');
  toast.addEventListener('animationend', () => toast.remove());
}

// ==========================================================================
// Utility Functions
// ==========================================================================

function toRadians(deg) {
  switch (State.angleMode) {
    case 'RAD': return deg;
    case 'GRAD': return deg * (Math.PI / 200);
    default: return deg * (Math.PI / 180);
  }
}

function toDegrees(rad) {
  switch (State.angleMode) {
    case 'RAD': return rad;
    case 'GRAD': return rad * (200 / Math.PI);
    default: return rad * (180 / Math.PI);
  }
}

function factorial(n) {
  if (n < 0 || n !== Math.floor(n) || n > 170) return NaN;
  if (n <= 1) return 1;
  let result = 1;
  for (let i = 2; i <= n; i++) result *= i;
  return result;
}

function throwError(message) {
  throw new Error(message);
}

function updateStatus(message) {
  Elements.calcStatus.textContent = message;
  // Reset to ready after delay
  setTimeout(() => {
    if (Elements.calcStatus.textContent === message) {
      Elements.calcStatus.textContent = 'Ready';
    }
  }, 2000);
}

// ==========================================================================
// Particles Background
// ==========================================================================

function createParticles() {
  const container = document.getElementById('particles');
  const particleCount = window.innerWidth < 640 ? 15 : 30;

  for (let i = 0; i < particleCount; i++) {
    const particle = document.createElement('div');
    particle.className = 'particle';
    particle.style.left = `${Math.random() * 100}%`;
    particle.style.animationDelay = `${Math.random() * 8}s`;
    particle.style.animationDuration = `${6 + Math.random() * 4}s`;
    const size = 2 + Math.random() * 4;
    particle.style.width = `${size}px`;
    particle.style.height = `${size}px`;
    container.appendChild(particle);
  }
}

// ==========================================================================
// Intersection Observer for Performance
// ==========================================================================

function setupIntersectionObserver() {
  const observer = new IntersectionObserver((entries) => {
    entries.forEach(entry => {
      if (entry.target === Elements.calculatorCard) {
        document.body.classList.toggle('calculator-visible', entry.isIntersecting);
      }
    });
  }, { threshold: 0.1 });

  observer.observe(Elements.calculatorCard);
}

// ==========================================================================
// Accessibility Announcements
// ==========================================================================

function announceReady() {
  // Create live region for screen readers
  const liveRegion = document.createElement('div');
  liveRegion.setAttribute('role', 'status');
  liveRegion.setAttribute('aria-live', 'polite');
  liveRegion.setAttribute('aria-atomic', 'true');
  liveRegion.className = 'sr-only';
  liveRegion.style.cssText = 'position:absolute;width:1px;height:1px;padding:0;margin:-1px;overflow:hidden;clip:rect(0,0,0,0);white-space:nowrap;border:0;';
  liveRegion.id = 'calcura-live';
  document.body.appendChild(liveRegion);

  // Announce after a brief delay
  setTimeout(() => {
    liveRegion.textContent = 'Calcura ready. Press question mark for keyboard shortcuts.';
  }, 1000);
}

// ==========================================================================
// Error Boundary
// ==========================================================================

window.addEventListener('error', (event) => {
  console.error('Calcura error:', event.error);
  showToast('An unexpected error occurred', 'error');
});

window.addEventListener('unhandledrejection', (event) => {
  console.error('Calcura unhandled rejection:', event.reason);
  showToast('An unexpected error occurred', 'error');
});

// ==========================================================================
// Service Worker Registration (for PWA)
// ==========================================================================

if ('serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('/sw.js').catch(() => {
      // SW registration failed silently
    });
  });
}

// ==========================================================================
// Export for testing
// ==========================================================================

if (typeof module !== 'undefined' && module.exports) {
  module.exports = {
    State,
    calculate,
    formatNumber,
    toRadians,
    toDegrees,
    factorial
  };
}