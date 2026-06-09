import { vi } from 'vitest'

// Mock localStorage
const localStorageMock = (() => {
  let store = {}
  return {
    getItem: vi.fn((key) => store[key] || null),
    setItem: vi.fn((key, value) => { store[key] = value }),
    removeItem: vi.fn((key) => { delete store[key] }),
    clear: vi.fn(() => { store = {} })
  }
})()

Object.defineProperty(global, 'localStorage', {
  value: localStorageMock,
  writable: true
})

// Mock Element Plus
vi.mock('element-plus', () => ({
  ElMessage: {
    success: vi.fn(),
    error: vi.fn(),
    warning: vi.fn(),
    info: vi.fn()
  },
  ElMessageBox: {
    confirm: vi.fn(() => Promise.resolve()),
    alert: vi.fn(() => Promise.resolve())
  },
  ElNotification: vi.fn()
}))

// Mock Element Plus icons
vi.mock('@element-plus/icons-vue', () => {
  const icons = {}
  const iconNames = [
    'Search', 'Message', 'ChatDotRound', 'School', 'Edit', 'UserFilled',
    'ArrowDown', 'User', 'Document', 'SwitchButton', 'Star', 'StarFilled',
    'Share', 'Top', 'View', 'TrendCharts', 'ChatLineSquare', 'Picture',
    'Close', 'Delete', 'Plus', 'Upload', 'Camera', 'Lock', 'Loading',
    'MagicStick', 'ChatLineRound'
  ]
  iconNames.forEach(name => {
    icons[name] = { name, template: `<span>${name}</span>` }
  })
  return icons
})

// Mock router
vi.mock('vue-router', async () => {
  const actual = await vi.importActual('vue-router')
  return {
    ...actual,
    useRouter: () => ({
      push: vi.fn(),
      replace: vi.fn(),
      back: vi.fn(),
      currentRoute: { value: { path: '/' } }
    }),
    useRoute: () => ({
      params: {},
      query: {},
      path: '/',
      name: 'Home',
      meta: {}
    })
  }
})
