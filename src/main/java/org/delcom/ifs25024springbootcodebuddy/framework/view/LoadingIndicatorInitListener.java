package org.delcom.ifs25024springbootcodebuddy.framework.view;

import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.jsoup.nodes.DataNode;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Component;

/**
 * Mengatur indikator loading global Vaadin (muncul setelah 150 ms, berubah setelah 600 ms
 * dan 1500 ms) serta melengkapi halaman awal (bootstrap) agar tidak kosong selama Vaadin
 * belum selesai menggambar tampilan.
 */
@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {

    private static final String DEFAULT_TITLE = "CodeBuddy";

    /** Kerangka awal: judul, landmark main, dan h1 sudah ada sebelum JavaScript Vaadin selesai. */
    private static final String BOOT_SHELL = """
            <main id="boot-shell" style="position:fixed;inset:0;z-index:2147483000;background:#fff;color:#1b2a3a;\
            font-family:system-ui,sans-serif;padding:2rem;display:flex;flex-direction:column;\
            justify-content:center;text-align:center;">\
            <h1 style="margin:0 0 .5rem;font-size:4rem;line-height:1.2;">CodeBuddy</h1>\
            <p style="margin:0;font-size:1.25rem;">Memuat aplikasi...</p></main>""";

    /**
     * Berjalan segera setelah halaman dimuat: menandai indikator koneksi sebagai live region
     * (status) dan membuang kerangka awal begitu tampilan sebenarnya (role=main) muncul.
     */
    private static final String BOOT_SCRIPT = """
            (function () {
                var shellRemoved = false;
                var scheduled = false;
                var observer = null;
                var finishShell = function () {
                    shellRemoved = true;
                    observer.disconnect();
                    observer.observe(document.body, { childList: true });
                };
                var run = function () {
                    scheduled = false;
                    document.querySelectorAll('vaadin-connection-indicator').forEach(function (el) {
                        if (el.getAttribute('role') !== 'status') {
                            el.setAttribute('role', 'status');
                            el.setAttribute('aria-live', 'polite');
                        }
                    });
                    if (!shellRemoved) {
                        var shell = document.getElementById('boot-shell');
                        if (!shell) {
                            finishShell();
                        } else if (document.querySelector('[role="main"]:not(#boot-shell)')) {
                            shell.remove();
                            finishShell();
                        }
                    }
                };
                observer = new MutationObserver(function () {
                    if (!scheduled) {
                        scheduled = true;
                        requestAnimationFrame(run);
                    }
                });
                observer.observe(document.body, { childList: true, subtree: true });
                // Bila tampilan sebenarnya belum muncul setelah 15 detik, kerangka awal tetap dipertahankan
                // (landmark main + h1 selalu ada) dan hanya pesannya yang diganti.
                setTimeout(function () {
                    var shell = document.getElementById('boot-shell');
                    if (shell && !document.querySelector('[role="main"]:not(#boot-shell)')) {
                        var p = shell.querySelector('p');
                        if (p) { p.textContent = 'Aplikasi belum selesai dimuat. Muat ulang halaman ini.'; }
                    }
                }, 15000);
                run();
            })();
            """;

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.addIndexHtmlRequestListener(response -> {
            Document document = response.getDocument();
            if (document.title().isBlank()) {
                document.title(DEFAULT_TITLE);
            }
            // Pengganti ikon dari @PWA (tanpa service worker dan manifest yang membebani pemuatan awal).
            document.head().appendElement("link")
                    .attr("rel", "icon").attr("type", "image/png").attr("href", "icons/icon.png");
            document.body().prepend(BOOT_SHELL);
            document.body().appendElement("script").appendChild(new DataNode(BOOT_SCRIPT));
        });

        event.getSource().addUIInitListener(uiEvent -> {
            var config = uiEvent.getUI().getLoadingIndicatorConfiguration();
            config.setFirstDelay(150);
            config.setSecondDelay(600);
            config.setThirdDelay(1500);
        });
    }
}
