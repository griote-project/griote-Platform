import { createRoot } from 'react-dom/client'
import App from './App.tsx'
import './index.css'
import { EDIT_MODE } from './lib/site/content'
import { startEditBridge } from './lib/site/editBridge'
import { installRipple } from './lib/ripple'
import { captureInstallPrompt, registerWorker } from './lib/install'
import { keepSessionAlive } from './lib/axios'

installRipple()
if (EDIT_MODE) startEditBridge()
// The editor shows the site inside a frame: it must not be offered as an app there.
if (!EDIT_MODE) {
  keepSessionAlive()
  captureInstallPrompt()
  if (import.meta.env.PROD) registerWorker()
}

// A page opened before a release asks for a file that release replaced: one reload brings the new
// ones. The flag stops a loop if the file is really gone.
window.addEventListener("vite:preloadError", () => {
  if (sessionStorage.getItem("griote.reloaded") === "1") return
  sessionStorage.setItem("griote.reloaded", "1")
  window.location.reload()
})

createRoot(document.getElementById("root")!).render(<App />);
