package com.newtube.mobile.ui.settings;

import android.content.Context;
import android.graphics.Outline;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.ui.common.FocusRing;
import com.newtube.mobile.ui.common.MobileSheets;

// TubePrime: Support / Sponsor sheet with Binance Pay QR and maintainer links.
public final class CoffeeSheet {
    private CoffeeSheet() { }

    public static void show(Context context) {
        BottomSheetDialog sheet = com.newtube.mobile.ui.common.Haptics.watch(new BottomSheetDialog(context)); // MEETUBE(glass): frosted
        Context themed = sheet.getContext();
        ViewGroup root = (ViewGroup) LayoutInflater.from(themed).inflate(R.layout.sheet_mobile_coffee, null);
        root.findViewById(R.id.coffee_github).setOnClickListener(v -> {
            Utils.openLinkExt(context, context.getString(R.string.mobile_settings_coffee_github_url));
            sheet.dismiss();
        });
        root.findViewById(R.id.coffee_facebook).setOnClickListener(v -> {
            Utils.openLinkExt(context, context.getString(R.string.mobile_settings_coffee_facebook_url));
            sheet.dismiss();
        });
        View qr = root.findViewById(R.id.coffee_qr);
        qr.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(),
                        16 * view.getResources().getDisplayMetrics().density);
            }
        });
        qr.setClipToOutline(true);
        sheet.setContentView(root);
        sheet.setOnShowListener(dialog -> MobileSheets.expandTo(sheet, 0.9f));
        sheet.getBehavior().setSkipCollapsed(true);
        sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        FocusRing.install(sheet.getWindow());
        FocusRing.focusFirstRow(sheet.getWindow());
        sheet.show();
    }
}
