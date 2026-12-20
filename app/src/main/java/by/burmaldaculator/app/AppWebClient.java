package by.burmaldaculator.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.ViewGroup;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** A dead WebView cannot be reused. Let the user recreate its screen without a restart loop. */
class AppWebClient extends WebViewClient {
    private final Activity host;

    AppWebClient(Activity host) {
        this.host = host;
    }

    static void dispose(WebView view) {
        if (view.getParent() instanceof ViewGroup) {
            ((ViewGroup) view.getParent()).removeView(view);
            view.destroy();
        }
    }

    @Override public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
        dispose(view);
        if (!host.isFinishing() && !host.isDestroyed()) {
            new AlertDialog.Builder(host)
                    .setMessage(R.string.renderer_error)
                    .setPositiveButton(R.string.retry, (dialog, which) -> host.recreate())
                    .setNegativeButton(R.string.close, (dialog, which) -> host.finish())
                    .setCancelable(false)
                    .show();
        }
        return true;
    }
}
