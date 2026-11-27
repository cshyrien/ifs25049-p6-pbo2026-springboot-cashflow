package org.delcom.ifs25049springbootcashflow.framework.view;

import com.vaadin.flow.component.page.LoadingIndicatorConfiguration;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

/**
 * Konfigurasi indikator loading global untuk tindakan yang memerlukan waktu tunggu.
 */
@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {

    /**
     * Indikator koneksi bawaan Vaadin ditambahkan di luar landmark halaman sehingga Axe
     * melaporkan "All page content should be contained by landmarks". Menandainya sebagai
     * live region (role="status") sesuai fungsinya sebagai penyampai status koneksi.
     */
    private static final String MARK_CONNECTION_INDICATOR_AS_STATUS = """
            const mark = () => {
              const el = document.querySelector('vaadin-connection-indicator');
              if (!el) { return false; }
              el.setAttribute('role', 'status');
              el.setAttribute('aria-live', 'polite');
              return true;
            };
            if (!mark()) {
              const observer = new MutationObserver(() => { if (mark()) { observer.disconnect(); } });
              observer.observe(document.body, { childList: true });
            }
            """;

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(uiEvent -> {
            LoadingIndicatorConfiguration conf = uiEvent.getUI().getLoadingIndicatorConfiguration();
            conf.setApplyDefaultTheme(true);
            conf.setFirstDelay(150);
            conf.setSecondDelay(600);
            conf.setThirdDelay(1500);
            uiEvent.getUI().getPage().executeJs(MARK_CONNECTION_INDICATOR_AS_STATUS);
        });
    }
}