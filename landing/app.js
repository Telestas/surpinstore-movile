(async () => {
  const status = document.getElementById('release-status');
  const button = document.getElementById('download');
  try {
    const response = await fetch('https://api.github.com/repos/Telestas/surpinstore-movile/releases/latest', { headers: { Accept: 'application/vnd.github+json' } });
    if (response.status === 404) {
      status.textContent = 'Todavía no hay una versión publicada. Vuelve pronto.';
      return;
    }
    if (!response.ok) throw new Error('Release unavailable');
    const release = await response.json();
    const asset = release.assets.find(item => item.name === 'Surpin.apk' && item.state === 'uploaded');
    if (!asset || !/^v(?:0|[1-9]\d*)\.(?:0|[1-9]\d*)\.(?:0|[1-9]\d*)$/.test(release.tag_name)) throw new Error('APK unavailable');
    button.href = `https://github.com/Telestas/surpinstore-movile/releases/download/${encodeURIComponent(release.tag_name)}/Surpin.apk`;
    button.textContent = 'Descargar para Android';
    status.textContent = `Última versión: ${release.tag_name} · APK de prueba`;
  } catch {
    status.textContent = 'No pudimos consultar la versión. Puedes revisar las publicaciones en GitHub.';
  }
})();
