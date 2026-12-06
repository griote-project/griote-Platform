import { createRoot } from 'react-dom/client'
import App from './App.tsx'
import './index.css'
import { EDIT_MODE } from './lib/site/content'
import { startEditBridge } from './lib/site/editBridge'
import { installRipple } from './lib/ripple'

installRipple()
if (EDIT_MODE) startEditBridge()

// A page opened before a release asks for a file that release replaced: one reload brings the new
// ones. The flag stops a loop if the file is really gone.
window.addEventListener("vite:preloadError", () => {
  if (sessionStorage.getItem("griote.reloaded") === "1") return
  sessionStorage.setItem("griote.reloaded", "1")
  window.location.reload()
})

createRoot(document.getElementById("root")!).render(<App />);
