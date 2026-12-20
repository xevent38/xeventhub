const { app, BrowserWindow, Menu, shell, session, dialog } = require("electron");

const APP_URL = "https://xeventhub.lovable.app/";
const APP_HOST = "xeventhub.lovable.app";
const APP_ID = "com.xeventhub.desktop";
const WINDOW_BACKGROUND = "#090a12";

let mainWindow = null;

function parsedUrl(rawUrl) {
  try {
    return new URL(rawUrl);
  } catch {
    return null;
  }
}

function isAllowedInsideApp(rawUrl) {
  const url = parsedUrl(rawUrl);
  if (!url || url.protocol !== "https:") return false;

  const host = url.hostname.toLowerCase();
  return (
    host === APP_HOST ||
    host === "accounts.google.com" ||
    host === "consent.google.com" ||
    host === "myaccount.google.com" ||
    host === "oauth2.googleapis.com" ||
    host.endsWith(".supabase.co")
  );
}

function openExternalSafely(rawUrl) {
  const url = parsedUrl(rawUrl);
  if (url && (url.protocol === "https:" || url.protocol === "http:")) {
    return shell.openExternal(url.toString());
  }

  if (typeof rawUrl === "string" && /^(mailto|tel):/i.test(rawUrl)) {
    return shell.openExternal(rawUrl);
  }

  return Promise.resolve();
}

function injectDesktopPolish(webContents) {
  const css = [
    "html, body { margin-top: 0 !important; padding-top: 0 !important; }",
    "body > #root, body > div:first-child, #root { margin-top: 0 !important; padding-top: 0 !important; }",
    "body > #root > :first-child, body > div:first-child > :first-child, #root > :first-child { margin-top: 0 !important; padding-top: 0 !important; }",
    "#lovable-badge, .lovable-badge, [data-lovable-badge] { display: none !important; visibility: hidden !important; }"
  ].join("\n");

  webContents.insertCSS(css, { cssOrigin: "user" }).catch((error) => {
    console.warn("xeventhub desktop styling could not be injected:", error);
  });
}

function configureWebContents(webContents) {
  webContents.on("will-navigate", (event, targetUrl) => {
    if (isAllowedInsideApp(targetUrl)) return;
    event.preventDefault();
    void openExternalSafely(targetUrl);
  });

  webContents.on("will-redirect", (event, targetUrl) => {
    if (isAllowedInsideApp(targetUrl)) return;
    event.preventDefault();
    void openExternalSafely(targetUrl);
  });

  webContents.on("did-finish-load", () => injectDesktopPolish(webContents));

  webContents.setWindowOpenHandler(({ url }) => {
    if (isAllowedInsideApp(url)) {
      return {
        action: "allow",
        overrideBrowserWindowOptions: {
          width: 560,
          height: 760,
          minWidth: 420,
          minHeight: 560,
          autoHideMenuBar: true,
          backgroundColor: WINDOW_BACKGROUND,
          webPreferences: {
            nodeIntegration: false,
            contextIsolation: true,
            sandbox: true,
            partition: "persist:xeventhub"
          }
        }
      };
    }

    void openExternalSafely(url);
    return { action: "deny" };
  });
}

function createApplicationMenu() {
  const template = [];

  if (process.platform === "darwin") {
    template.push({
      label: app.name,
      submenu: [
        { role: "about", label: "Sobre o xeventhub" },
        { type: "separator" },
        { role: "services", label: "Serviços" },
        { type: "separator" },
        { role: "hide", label: "Ocultar xeventhub" },
        { role: "hideOthers", label: "Ocultar outros" },
        { role: "unhide", label: "Mostrar tudo" },
        { type: "separator" },
        { role: "quit", label: "Sair do xeventhub" }
      ]
    });
  }

  template.push(
    {
      label: "Arquivo",
      submenu: [
        {
          label: "Página inicial",
          accelerator: "Alt+Home",
          click: () => mainWindow?.loadURL(APP_URL)
        },
        {
          label: "Recarregar",
          accelerator: "CmdOrCtrl+R",
          click: () => mainWindow?.webContents.reload()
        },
        { type: "separator" },
        { role: "close", label: "Fechar janela" },
        ...(process.platform === "darwin" ? [] : [{ role: "quit", label: "Sair" }])
      ]
    },
    {
      label: "Navegação",
      submenu: [
        {
          label: "Voltar",
          accelerator: "Alt+Left",
          click: () => {
            if (mainWindow?.webContents.canGoBack()) mainWindow.webContents.goBack();
          }
        },
        {
          label: "Avançar",
          accelerator: "Alt+Right",
          click: () => {
            if (mainWindow?.webContents.canGoForward()) mainWindow.webContents.goForward();
          }
        }
      ]
    },
    {
      label: "Exibir",
      submenu: [
        { role: "togglefullscreen", label: "Tela cheia", accelerator: "F11" },
        { type: "separator" },
        { role: "zoomIn", label: "Aumentar zoom", accelerator: "CmdOrCtrl+=" },
        { role: "zoomOut", label: "Diminuir zoom", accelerator: "CmdOrCtrl+-" },
        { role: "resetZoom", label: "Zoom padrão", accelerator: "CmdOrCtrl+0" },
        { type: "separator" },
        { role: "toggleDevTools", label: "Ferramentas de desenvolvedor", accelerator: "CmdOrCtrl+Shift+I" }
      ]
    },
    {
      label: "Ajuda",
      submenu: [
        {
          label: "Abrir xeventhub no navegador",
          click: () => void shell.openExternal(APP_URL)
        },
        {
          label: "Código-fonte",
          click: () => void shell.openExternal("https://github.com/xevent38/xeventhub-android")
        }
      ]
    }
  );

  Menu.setApplicationMenu(Menu.buildFromTemplate(template));
}

function installPermissionPolicy() {
  const defaultSession = session.fromPartition("persist:xeventhub");

  defaultSession.setPermissionRequestHandler((webContents, permission, callback, details) => {
    const requestingUrl = details?.requestingUrl || webContents?.getURL() || "";
    const url = parsedUrl(requestingUrl);
    const isAppOrigin = url?.protocol === "https:" && url.hostname === APP_HOST;

    // The desktop client asks only for browser notifications. Files are selected
    // through Chromium's native file picker and do not require broad disk access.
    callback(permission === "notifications" && isAppOrigin);
  });

  defaultSession.setPermissionCheckHandler((webContents, permission, requestingOrigin) => {
    const url = parsedUrl(requestingOrigin || webContents?.getURL() || "");
    return permission === "notifications" && url?.protocol === "https:" && url.hostname === APP_HOST;
  });

  return defaultSession;
}

function createMainWindow() {
  mainWindow = new BrowserWindow({
    width: 1360,
    height: 900,
    minWidth: 960,
    minHeight: 640,
    show: false,
    title: "xeventhub",
    backgroundColor: WINDOW_BACKGROUND,
    autoHideMenuBar: false,
    webPreferences: {
      nodeIntegration: false,
      contextIsolation: true,
      sandbox: true,
      webSecurity: true,
      partition: "persist:xeventhub"
    }
  });

  configureWebContents(mainWindow.webContents);

  mainWindow.once("ready-to-show", () => {
    mainWindow.show();
    if (process.platform !== "darwin" && !mainWindow.isMaximized()) {
      mainWindow.maximize();
    }
  });

  mainWindow.on("closed", () => {
    mainWindow = null;
  });

  mainWindow.webContents.on("render-process-gone", (_event, details) => {
    console.error("xeventhub renderer stopped:", details);
    if (mainWindow && !mainWindow.isDestroyed()) {
      dialog.showMessageBox(mainWindow, {
        type: "warning",
        title: "xeventhub",
        message: "A janela do xeventhub precisou ser reiniciada.",
        detail: "Tente recarregar o aplicativo.",
        buttons: ["OK"]
      });
    }
  });

  void mainWindow.loadURL(APP_URL);
}

app.whenReady().then(() => {
  app.setName("xeventhub");
  app.setAppUserModelId(APP_ID);
  installPermissionPolicy();
  createApplicationMenu();
  createMainWindow();

  app.on("activate", () => {
    if (BrowserWindow.getAllWindows().length === 0) createMainWindow();
  });
});

app.on("window-all-closed", () => {
  if (process.platform !== "darwin") app.quit();
});
