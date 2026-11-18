package com.mrpbox.emulator;

import android.app.Activity;

import java.util.List;

/**
 * Shared layout chooser used by the main settings screen and both in-game
 * menus.  It lists the built-in layouts, every named custom profile, and
 * entries to create or manage custom profiles.
 */
public final class KeypadLayoutDialog {
    public interface Listener {
        void onLayoutChanged(int mode);
    }

    private static final int[] BUILTIN_MODES = {
            KeypadView.MODE_HIDDEN,
            KeypadView.MODE_FULL,
            KeypadView.MODE_FULL_SWAPPED,
            KeypadView.MODE_SIMPLE,
            KeypadView.MODE_T9
    };

    private KeypadLayoutDialog() {
    }

    public static void show(final Activity activity, final Listener listener) {
        show(activity, listener, KeypadView.getSavedMode(activity));
    }

    /**
     * Shows the chooser with an explicit current mode.  In-game menus pass the
     * keypad's live mode because a per-game MRP config may differ from the
     * global default stored in settings.
     */
    public static void show(final Activity activity, final Listener listener,
                            final int currentMode) {
        final List<KeypadProfiles.Profile> profiles = KeypadProfiles.list(activity);
        int current = currentMode;
        int checked = builtinIndex(current);
        String activeId = KeypadProfiles.activeId(activity);
        if (current == KeypadView.MODE_CUSTOM) {
            for (int i = 0; i < profiles.size(); i++) {
                if (profiles.get(i).id.equals(activeId)) {
                    checked = BUILTIN_MODES.length + i;
                    break;
                }
            }
        }

        AppDialog.Builder builder = new AppDialog.Builder(activity)
                .title(AppText.CHOOSE_LAYOUT)
                .subtitle(AppText.LAYOUT_NOTE)
                .singleChoice(true, new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        if (which < BUILTIN_MODES.length) {
                            listener.onLayoutChanged(BUILTIN_MODES[which]);
                        } else if (which < BUILTIN_MODES.length + profiles.size()) {
                            KeypadProfiles.select(activity,
                                    profiles.get(which - BUILTIN_MODES.length).id);
                            listener.onLayoutChanged(KeypadView.MODE_CUSTOM);
                        }
                    }
                });
        builder.choice(AppText.HIDDEN, AppText.Keypad.NO_KEYPAD,
                0, checked == 0);
        builder.choice(AppText.FULL_KEYBOARD, AppText.Keypad.FULL_DESC,
                1, checked == 1);
        builder.choice(AppText.FULL_KEYBOARD_SWAPPED, AppText.Keypad.FULL_SWAPPED_DESC,
                2, checked == 2);
        builder.choice(AppText.SIMPLE_KEYBOARD, AppText.Keypad.SIMPLE_DESC,
                3, checked == 3);
        builder.choice(AppText.T9_KEYBOARD, AppText.Keypad.T9_DESC,
                4, checked == 4);
        for (int i = 0; i < profiles.size(); i++) {
            KeypadProfiles.Profile profile = profiles.get(i);
            boolean selected = checked == BUILTIN_MODES.length + i;
            builder.choice(AppText.Glue.CUSTOM_PREFIX + profile.name,
                    selected ? AppText.Keypad.CURRENTLY_USED : AppText.Keypad.TEMPLATE + KeypadView.modeName(profile.template),
                    BUILTIN_MODES.length + i, selected);
        }
        builder.item(AppText.NEW_CUSTOM_LAYOUT, AppText.Keypad.INPUT_NAME, new Runnable() {
            @Override
            public void run() {
                promptName(activity, KeypadProfiles.nextDefaultName(activity),
                        new NameListener() {
                            @Override
                            public void onName(final String name) {
                                promptTemplate(activity, new TemplateListener() {
                                    @Override
                                    public void onTemplate(int template) {
                                        KeypadProfiles.Profile profile =
                                                KeypadProfiles.create(activity, name, template);
                                        KeypadProfiles.select(activity, profile.id);
                                        listener.onLayoutChanged(KeypadView.MODE_CUSTOM);
                                    }
                                });
                            }
                        });
            }
        });
        builder.item(AppText.MANAGE_CUSTOM_LAYOUT, AppText.Keypad.MANAGE_HINT, new Runnable() {
            @Override
            public void run() {
                manage(activity, listener);
            }
        });
        builder.negative(AppText.CANCEL, null);
        builder.show();
    }

    private static int builtinIndex(int mode) {
        for (int i = 0; i < BUILTIN_MODES.length; i++) {
            if (BUILTIN_MODES[i] == mode) {
                return i;
            }
        }
        return -1;
    }

    private interface NameListener {
        void onName(String name);
    }

    private static void promptName(final Activity activity, String initial,
                                   final NameListener listener) {
        AppDialog.showInput(activity, AppText.LAYOUT_NAME, AppText.Keypad.NAME_HINT,
                initial, AppText.Keypad.NAME_EXAMPLE, new AppDialog.OnInput() {
                    @Override
                    public void onInput(String text) {
                        String name = text == null ? "" : text.trim();
                        if (name.length() == 0) {
                            name = AppText.CUSTOM_LAYOUT;
                        }
                        listener.onName(name);
                    }
                });
    }

    private interface TemplateListener {
        void onTemplate(int template);
    }

    private static void promptTemplate(final Activity activity, final TemplateListener listener) {
        final String[] names = {AppText.TEMPLATE_FULL,
                AppText.TEMPLATE_FULL_SWAPPED, AppText.TEMPLATE_SIMPLE,
                AppText.TEMPLATE_T9};
        final int[] values = {KeypadView.MODE_FULL, KeypadView.MODE_FULL_SWAPPED,
                KeypadView.MODE_SIMPLE, KeypadView.MODE_T9};
        AppDialog.showChoice(activity, AppText.CHOOSE_TEMPLATE,
                AppText.Keypad.TEMPLATE_HINT,
                names, 0, new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        listener.onTemplate(values[which]);
                    }
                });
    }

    private static void manage(final Activity activity, final Listener listener) {
        final List<KeypadProfiles.Profile> profiles = KeypadProfiles.list(activity);
        if (profiles.isEmpty()) {
            AppDialog.showMessage(activity, AppText.Keypad.MANAGE_LAYOUT, AppText.Keypad.NO_CUSTOM);
            return;
        }
        final String[] names = new String[profiles.size()];
        for (int i = 0; i < profiles.size(); i++) {
            names[i] = profiles.get(i).name;
        }
        AppDialog.showActions(activity, AppText.Keypad.MANAGE_LAYOUT, AppText.Keypad.CHOOSE_TO_MANAGE, names,
                new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        showProfileActions(activity, listener, profiles.get(which));
                    }
                });
    }

    private static void showProfileActions(final Activity activity, final Listener listener,
                                           final KeypadProfiles.Profile profile) {
        final String[] actions = {AppText.Files.RENAME, AppText.Keypad.CHANGE_TEMPLATE, AppText.DELETE};
        AppDialog.showActions(activity, profile.name,
                AppText.CUSTOM_LAYOUT, actions, new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int action) {
                        if (action == 0) {
                            promptName(activity, profile.name, new NameListener() {
                                @Override
                                public void onName(String name) {
                                    KeypadProfiles.rename(activity, profile.id, name);
                                    listener.onLayoutChanged(
                                            KeypadView.getSavedMode(activity));
                                }
                            });
                        } else if (action == 1) {
                            promptTemplate(activity, new TemplateListener() {
                                @Override
                                public void onTemplate(int template) {
                                    KeypadProfiles.setTemplate(activity, profile.id, template);
                                    KeypadProfiles.select(activity, profile.id);
                                    listener.onLayoutChanged(KeypadView.MODE_CUSTOM);
                                }
                            });
                        } else {
                            confirmDelete(activity, listener, profile);
                        }
                    }
                });
    }

    private static void confirmDelete(final Activity activity, final Listener listener,
                                      final KeypadProfiles.Profile profile) {
        AppDialog.showConfirm(activity, AppText.Keypad.DELETE_LAYOUT,
                AppText.Files.CONFIRM_DELETE + profile.name + AppText.Keypad.DELETE_LAYOUT_SUFFIX,
                AppText.DELETE, new Runnable() {
                    @Override
                    public void run() {
                        boolean wasActive = profile.id.equals(
                                KeypadProfiles.activeId(activity));
                        KeypadProfiles.delete(activity, profile.id);
                        KeypadProfiles.Profile next = KeypadProfiles.active(activity);
                        int mode = KeypadView.getSavedMode(activity);
                        if (wasActive && mode == KeypadView.MODE_CUSTOM) {
                            KeypadProfiles.select(activity, next.id);
                            listener.onLayoutChanged(KeypadView.MODE_CUSTOM);
                        } else {
                            listener.onLayoutChanged(mode);
                        }
                    }
                });
    }
}
