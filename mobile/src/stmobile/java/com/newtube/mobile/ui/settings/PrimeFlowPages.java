package com.newtube.mobile.ui.settings;

import android.content.Context;
import android.widget.EditText;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.ui.common.MobileSnackbar;
import com.newtube.mobile.ui.common.PrimeFlow;

import java.util.ArrayList;
import java.util.List;

/**
 * Settings > PrimeFlow: Flow-inspired on-device local recommendations, channel blocker,
 * and topic/keyword filters — 100% private on this phone.
 */
final class PrimeFlowPages {
    private PrimeFlowPages() {
    }

    @NonNull
    static SettingsPages.Page page(@NonNull Context context) {
        List<SettingsRow> rows = new ArrayList<>();

        rows.add(SettingsRow.note(
                "PrimeFlow runs 100% on your phone (inspired by FlowNeuro). Block noisy channels or topics and boost feeds from your local watch taste — nothing leaves your device."));

        rows.add(SettingsRow.header("On-Device Taste Engine"));
        rows.add(SettingsRow.toggle(
                "Local taste ranking",
                "Learns your favorite channels & topics locally and gently boosts matching videos on Home",
                () -> PrimeFlow.isTasteEnabled(context),
                on -> {
                    PrimeFlow.setTasteEnabled(context, on);
                    BrowsePresenter.instance(context).refresh(false);
                }));
        rows.add(SettingsRow.action(
                "Inspect local taste profile",
                "View the channels & topics PrimeFlow learned on this phone",
                page -> new MaterialAlertDialogBuilder(page.requireContext(), R.style.MobileAlertDialog)
                        .setTitle("Your Local Taste Profile")
                        .setMessage(PrimeFlow.describeTasteProfile(page.requireContext()))
                        .setPositiveButton(android.R.string.ok, null)
                        .setNeutralButton("Reset profile", (d, w) -> {
                            PrimeFlow.clearTasteProfile(page.requireContext());
                            MobileSnackbar.show(page.requireContext(), "Local taste profile cleared");
                            page.rebuild();
                        })
                        .show()));

        rows.add(SettingsRow.divider());
        rows.add(SettingsRow.header("Content & Topic Filters"));

        rows.add(SettingsRow.toggle(
                "Hide live streams on Home",
                "Keep active livestreams out of your Home feed",
                () -> PrimeFlow.isHideLiveOnHome(context),
                on -> {
                    PrimeFlow.setHideLiveOnHome(context, on);
                    BrowsePresenter.instance(context).refresh(false);
                }));

        rows.add(SettingsRow.action(
                "Add blocked channel",
                "Hide all videos from a channel across Home, Feeds & Search",
                page -> showAddDialog(page, "Block Channel", "Channel name (e.g. MrBeast)",
                        text -> {
                            PrimeFlow.addBlockedChannel(page.requireContext(), text);
                            BrowsePresenter.instance(page.requireContext()).refresh(false);
                            MobileSnackbar.show(page.requireContext(), "Blocked channel: " + text);
                            page.rebuild();
                        })));

        rows.add(SettingsRow.action(
                "Add blocked keywords / topics",
                "Comma-separated words to hide (e.g. brainrot, prank, reaction)",
                page -> showAddDialog(page, "Block Keywords / Topics", "brainrot, prank, reaction",
                        text -> {
                            PrimeFlow.addBlockedKeywords(page.requireContext(), text);
                            BrowsePresenter.instance(page.requireContext()).refresh(false);
                            MobileSnackbar.show(page.requireContext(), "Added keyword filter");
                            page.rebuild();
                        })));

        List<String> channels = PrimeFlow.getBlockedChannels(context);
        if (!channels.isEmpty()) {
            rows.add(SettingsRow.header("Blocked Channels (" + channels.size() + ")"));
            for (String ch : channels) {
                rows.add(SettingsRow.action(ch, "Tap to unblock channel", page -> {
                    PrimeFlow.removeBlockedChannel(page.requireContext(), ch);
                    BrowsePresenter.instance(page.requireContext()).refresh(false);
                    MobileSnackbar.show(page.requireContext(), "Unblocked " + ch);
                    page.rebuild();
                }));
            }
        }

        List<String> keywords = PrimeFlow.getBlockedKeywords(context);
        if (!keywords.isEmpty()) {
            rows.add(SettingsRow.header("Blocked Keywords (" + keywords.size() + ")"));
            for (String kw : keywords) {
                rows.add(SettingsRow.action("# " + kw, "Tap to remove keyword filter", page -> {
                    PrimeFlow.removeBlockedKeyword(page.requireContext(), kw);
                    BrowsePresenter.instance(page.requireContext()).refresh(false);
                    MobileSnackbar.show(page.requireContext(), "Removed filter: " + kw);
                    page.rebuild();
                }));
            }
        }

        if (!channels.isEmpty() || !keywords.isEmpty()) {
            rows.add(SettingsRow.divider());
            rows.add(SettingsRow.action(
                    "Clear all filters",
                    "Remove all blocked channels and keywords",
                    page -> new MaterialAlertDialogBuilder(page.requireContext(), R.style.MobileAlertDialog)
                            .setTitle("Clear all PrimeFlow filters?")
                            .setMessage("All blocked channels and topic keywords will be removed.")
                            .setPositiveButton("Clear", (d, w) -> {
                                PrimeFlow.clearBlocklists(page.requireContext());
                                BrowsePresenter.instance(page.requireContext()).refresh(false);
                                MobileSnackbar.show(page.requireContext(), "All filters cleared");
                                page.rebuild();
                            })
                            .setNegativeButton(android.R.string.cancel, null)
                            .show()));
        }

        return new SettingsPages.Page("PrimeFlow", rows);
    }

    private static void showAddDialog(
            @NonNull SettingsPageFragment page,
            @NonNull String title,
            @NonNull String hint,
            @NonNull java.util.function.Consumer<String> onAdd) {
        Context ctx = page.requireContext();
        EditText input = new EditText(ctx);
        input.setSingleLine(true);
        input.setHint(hint);
        FrameLayout frame = new FrameLayout(ctx);
        int pad = Math.round(24 * ctx.getResources().getDisplayMetrics().density);
        frame.setPadding(pad, pad / 3, pad, 0);
        frame.addView(input);
        new MaterialAlertDialogBuilder(ctx, R.style.MobileAlertDialog)
                .setTitle(title)
                .setView(frame)
                .setPositiveButton("Add", (d, w) -> {
                    String value = input.getText().toString().trim();
                    if (!value.isEmpty()) {
                        onAdd.accept(value);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
