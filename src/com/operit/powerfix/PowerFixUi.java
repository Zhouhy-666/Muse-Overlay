package com.operit.powerfix;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.RotateDrawable;
import android.animation.ObjectAnimator;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** Shared native view styles for the wide and split-screen layouts. */
final class PowerFixUi {
    private final Activity activity;
    final int page, surface, ink, secondary, primary, onPrimary, tonal, line, status, success, danger;
    final boolean compact;

    PowerFixUi(Activity activity) {
        this.activity = activity;
        page = activity.getColor(R.color.page);
        surface = activity.getColor(R.color.surface);
        ink = activity.getColor(R.color.ink);
        secondary = activity.getColor(R.color.secondary);
        primary = activity.getColor(R.color.primary);
        onPrimary = activity.getColor(R.color.on_primary);
        tonal = activity.getColor(R.color.tonal);
        line = activity.getColor(R.color.line);
        status = activity.getColor(R.color.status);
        success = activity.getColor(R.color.success);
        danger = activity.getColor(R.color.danger);
        Configuration config = activity.getResources().getConfiguration();
        compact = config.screenHeightDp < 490;
        if (Build.VERSION.SDK_INT >= 27 && (config.uiMode & Configuration.UI_MODE_NIGHT_MASK)
                != Configuration.UI_MODE_NIGHT_YES) {
            activity.getWindow().setNavigationBarColor(page);
            View decor = activity.getWindow().getDecorView();
            decor.setSystemUiVisibility(decor.getSystemUiVisibility()
                    | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }
    }

    int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    LinearLayout.LayoutParams params(int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        lp.topMargin = dp(top);
        return lp;
    }

    void stretch(View child) {
        child.setLayoutParams(new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1));
    }

    LinearLayout column(LinearLayout parent, int top) {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        if (parent != null) {
            parent.addView(layout, params(top));
        }
        return layout;
    }

    LinearLayout row(LinearLayout parent, int top) {
        LinearLayout layout = column(parent, top);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    LinearLayout panel(LinearLayout parent, int top) {
        LinearLayout layout = column(parent, top);
        int pad = dp(compact ? 12 : 16);
        layout.setPadding(pad, dp(compact ? 10 : 14), pad, dp(compact ? 12 : 16));
        layout.setBackground(round(surface, 20));
        return layout;
    }

    GradientDrawable round(int color, int radius) {
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(radius));
        background.setColor(color);
        return background;
    }

    void divider(LinearLayout parent, int gap) {
        LinearLayout.LayoutParams lp = params(gap);
        lp.height = 1;
        lp.bottomMargin = dp(gap);
        View rule = new View(activity);
        rule.setBackgroundColor(line);
        parent.addView(rule, lp);
    }

    void settingsDivider(LinearLayout parent,boolean large,int gap) {
        LinearLayout.LayoutParams p=params(gap);
        p.height=1;
        p.setMarginStart(dp(large?42:38));
        p.bottomMargin=dp(gap);
        View divider=new View(activity);
        divider.setBackgroundColor(line);
        parent.addView(divider,p);
    }

    void groupTitle(LinearLayout parent,String label) {
        TextView title=text(parent,label,13,activity.getColor(R.color.section),20);
        title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        title.setPadding(dp(16),0,0,0);
        if(Build.VERSION.SDK_INT>=28) title.setAccessibilityHeading(true);
    }

    TextView text(LinearLayout parent, String label, int size, int color, int top) {
        TextView text = new TextView(activity);
        text.setText(label);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setIncludeFontPadding(false);
        text.setLineSpacing(dp(3), 1);
        text.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);
        parent.addView(text, params(top));
        return text;
    }

    TextView title(LinearLayout parent, String label, int size, int top) {
        TextView title = text(parent, label, size, ink, top);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        if (Build.VERSION.SDK_INT >= 28) {
            title.setAccessibilityHeading(true);
        }
        return title;
    }

    TextView body(LinearLayout parent, String label, int top) {
        return text(parent, label, 14, secondary, top);
    }

    void section(LinearLayout parent, String label) {
        TextView heading = text(parent, label, 13, activity.getColor(R.color.section), 0);
        heading.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        heading.setPadding(0, dp(2), 0, dp(6));
        if (Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);
    }

    TextView feedback(LinearLayout parent) {
        TextView result = body(parent, "", 10);
        result.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        result.setVisibility(View.GONE);
        return result;
    }

    void show(TextView view, String message, int color) {
        view.setTextColor(color);
        view.setText(message);
        view.setVisibility(message == null || message.isEmpty() ? View.GONE : View.VISIBLE);
    }

    void step(LinearLayout parent, int index, String label, String detail) {
        LinearLayout row = row(parent, index == 1 ? 2 : 18);
        row.setGravity(Gravity.TOP);
        TextView number = text(row, Integer.toString(index), 14, primary, 0);
        number.setGravity(Gravity.CENTER);
        number.setTypeface(Typeface.DEFAULT_BOLD);
        number.setBackground(round(tonal, 32));
        int diameter = Math.max(dp(26), number.getLineHeight() + dp(6));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(diameter, diameter);
        lp.setMarginEnd(dp(12));
        number.setLayoutParams(lp);
        LinearLayout copy = column(row, 0);
        stretch(copy);
        title(copy, label, 16, 2);
        if (detail != null) {
            body(copy, detail, 5);
        }
    }

    private Button button(LinearLayout parent, String label, boolean filled, int top, Runnable action) {
        Button button = new Button(activity, null, android.R.attr.borderlessButtonStyle);
        button.setAllCaps(false);
        button.setText(label);
        button.setTextSize(filled ? 16 : 14);
        button.setTypeface(Typeface.create(filled ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        button.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},new int[]{secondary,filled ? onPrimary : primary}));
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(dp(12), dp(9), dp(12), dp(9));
        button.setGravity(filled ? Gravity.CENTER : Gravity.START | Gravity.CENTER_VERTICAL);
        button.setStateListAnimator(null);
        button.setBackgroundTintList(null);
        if (filled) {
            StateListDrawable background = new StateListDrawable();
            background.addState(new int[]{-android.R.attr.state_enabled}, round(line, 14));
            background.addState(new int[]{}, round(primary, 14));
            button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x32FFFFFF),background,round(Color.WHITE,14)));
        }
        else secondaryStyle(button,false);
        button.setOnClickListener(v -> action.run());
        parent.addView(button, params(top));
        return button;
    }

    private Drawable settingPressFeedback(int radius) {
        return new RowPressDrawable(activity,activity.getColor(R.color.pressed),primary,dp(radius),dp(2));
    }

    void secondaryStyle(Button button, boolean complete) {
        button.setBackground(settingPressFeedback(12));
        button.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},new int[]{secondary,complete ? status : primary}));
        button.setCompoundDrawablePadding(dp(button.getCompoundDrawablesRelative()[0]!=null ? 14 : 8));
    }

    enum SettingIcon {
        POWER(R.drawable.ic_setting_power,R.color.icon_y),
        ASSISTANT(R.drawable.ic_setting_assistant,R.color.icon_t),
        POWER_OFF(R.drawable.ic_setting_power_off,R.color.icon_o),
        WAVE(R.drawable.ic_setting_wave,R.color.icon_b),
        MOON(R.drawable.ic_setting_moon,R.color.icon_i),
        LOCK(R.drawable.ic_setting_lock,R.color.icon_s),
        SETTINGS(R.drawable.ic_setting_settings,R.color.icon_n),
        SHIELD_CHECK(R.drawable.ic_setting_shield_check,R.color.icon_b),
        MAINTENANCE(R.drawable.ic_setting_maintenance,R.color.icon_t),
        SLIDERS(R.drawable.ic_setting_sliders,R.color.icon_i),
        VOICE(R.drawable.ic_setting_voice,R.color.icon_t),
        TRANSFER(R.drawable.ic_setting_transfer,R.color.icon_t),
        SEARCH_RING(R.drawable.ic_setting_search_ring,R.color.icon_b),
        CLOCK(R.drawable.ic_setting_clock,R.color.icon_o),
        WINDOW(R.drawable.ic_setting_window,R.color.icon_i),
        AUTOSTART(R.drawable.ic_setting_autostart,R.color.icon_g),
        BATTERY(R.drawable.ic_setting_battery,R.color.icon_y),
        WRITE(R.drawable.ic_setting_write,R.color.icon_s),
        ACCESSIBILITY(R.drawable.ic_setting_accessibility,R.color.icon_b),
        PAIR(R.drawable.ic_setting_pair,R.color.icon_i),
        VIBRATE(R.drawable.ic_setting_vibrate,R.color.icon_y),
        PULSE(R.drawable.ic_setting_pulse,R.color.icon_o),
        STRENGTH(R.drawable.ic_setting_strength,R.color.icon_o),
        MIC(R.drawable.ic_setting_mic,R.color.icon_b),
        TRIGGER(R.drawable.ic_setting_trigger,R.color.icon_o),
        INFO(R.drawable.ic_setting_info,R.color.icon_n),
        UPDATE(R.drawable.ic_setting_update,R.color.icon_t),
        SPARK(R.drawable.ic_setting_spark,R.color.icon_i),
        CONTACTS(R.drawable.ic_setting_contacts,R.color.icon_g),
        PHONE(R.drawable.ic_setting_phone,R.color.icon_b),
        SHIELD(R.drawable.ic_setting_shield,R.color.icon_s),
        PERSON_CHECK(R.drawable.ic_setting_person_check,R.color.icon_t),
        COPY(R.drawable.ic_setting_copy,R.color.icon_b),
        CONTACT_LOCK(R.drawable.ic_setting_contact_lock,R.color.icon_s),
        HISTORY(R.drawable.ic_setting_history,R.color.icon_c),
        MESSAGE(R.drawable.ic_setting_message,R.color.icon_g),
        BELL(R.drawable.ic_setting_bell,R.color.icon_o),
        CAMERA(R.drawable.ic_setting_camera,R.color.icon_i),
        LOCATION(R.drawable.ic_setting_location,R.color.icon_g),
        NEARBY(R.drawable.ic_setting_nearby,R.color.icon_c),
        CALENDAR(R.drawable.ic_setting_calendar,R.color.icon_r),
        OPEN(R.drawable.ic_setting_open,R.color.icon_b),
        BOOK(R.drawable.ic_setting_book,R.color.icon_t),
        NETWORK(R.drawable.ic_setting_network,R.color.icon_b),
        LINK(R.drawable.ic_setting_link,R.color.icon_b),
        MAINTENANCE_GROUP(R.drawable.ic_setting_maintenance,R.color.icon_g),
        WAVE_CAPTURE(R.drawable.ic_setting_wave,R.color.icon_c),
        VOICE_DETECTION(R.drawable.ic_setting_voice,R.color.icon_v),
        SETTINGS_VOICE(R.drawable.ic_setting_settings,R.color.icon_s);
        final int glyph, color;
        SettingIcon(int glyph, int color) { this.glyph=glyph; this.color=color; }
    }

    private Drawable settingTile(SettingIcon icon, int size, boolean disabled) {
        Drawable glyph=activity.getDrawable(icon.glyph).mutate();
        int inset=dp(size==28?4:3);
        LayerDrawable tile=new LayerDrawable(new Drawable[]{round(activity.getColor(disabled ? R.color.icon_n : icon.color),size==28?8:7),glyph});
        tile.setLayerInset(1,inset,inset,inset,inset);
        if(disabled) tile.setAlpha(140);
        tile.setBounds(0,0,dp(size),dp(size));
        return tile;
    }

    void startIcon(TextView view, SettingIcon icon, boolean large) {
        int size=large?28:24;
        Drawable[] existing=view.getCompoundDrawablesRelative();
        StateListDrawable tile=new StateListDrawable();
        tile.addState(new int[]{-android.R.attr.state_enabled},settingTile(icon,size,true));
        tile.addState(new int[]{},settingTile(icon,size,false));
        tile.setBounds(0,0,dp(size),dp(size));
        view.setCompoundDrawablesRelative(tile,existing[1],existing[2],existing[3]);
        view.setCompoundDrawablePadding(dp(14));
    }

    void iconSection(LinearLayout parent,String label,SettingIcon icon,boolean large) {
        TextView heading=text(parent,label,17,ink,0);
        heading.setMinHeight(dp(large?56:48));
        heading.setGravity(Gravity.CENTER_VERTICAL);
        startIcon(heading,icon,large);
        if(Build.VERSION.SDK_INT>=28) heading.setAccessibilityHeading(true);
    }

    void startActionIcon(TextView view, SettingIcon icon) {
        Drawable[] old=view.getCompoundDrawablesRelative();
        Drawable glyph=activity.getDrawable(icon.glyph).mutate();
        glyph.setTint(view.getCurrentTextColor());
        glyph.setBounds(0,0,dp(20),dp(20));
        view.setCompoundDrawablesRelative(glyph,old[1],old[2],old[3]);
        view.setCompoundDrawablePadding(dp(8));
    }

    void endIcon(TextView view, int resource) {
        Drawable[] existing=view.getCompoundDrawablesRelative();
        Drawable end=resource==0?null:activity.getDrawable(resource).mutate();
        if (end!=null) {
            end.setTint(activity.getColor(R.color.chevron));
            end.setBounds(0,0,dp(20),dp(24));
        }
        view.setCompoundDrawablesRelative(existing[0],existing[1],end,existing[3]);
        if(existing[0]!=null) view.setCompoundDrawablePadding(dp(14));
    }

    Button settingRow(LinearLayout parent,String label,SettingIcon icon,boolean large,Runnable action) {
        Button button=link(parent,label,action);
        startIcon(button,icon,large);
        button.setTextSize(17);
        button.setTextColor(ink);
        button.setMinHeight(dp(56));
        button.setMinimumHeight(dp(56));
        button.setPadding(0,dp(10),0,dp(10));
        return button;
    }

    Button systemRow(LinearLayout parent,String label,SettingIcon icon,boolean large,Runnable action) {
        Button button=settingRow(parent,label,icon,large,action);
        endIcon(button,R.drawable.ic_external);
        return button;
    }

    Switch toggle(LinearLayout parent,String label,SettingIcon icon,boolean large,boolean checked) {
        Switch toggle=toggle(parent,label,checked);
        startIcon(toggle,icon,large);
        return toggle;
    }

    LinearLayout disclosure(LinearLayout parent,String label,SettingIcon icon,boolean large,boolean open) {
        return disclosure(parent,label,icon,large,open,null);
    }

    LinearLayout disclosure(LinearLayout parent,String label,SettingIcon icon,boolean large,boolean open,Runnable onOpen) {
        return disclosureRow(parent,label,icon,large,open,onOpen);
    }

    void navigation(Button button, boolean active, int iconRes) {
        button.setSelected(active);
        button.setTextColor(active ? primary : secondary);
        button.setTextSize(12);
        button.setTypeface(Typeface.create(active ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        button.setPadding(0,dp(7),0,dp(5));
        button.setMinHeight(dp(68));
        button.setMinimumHeight(dp(68));
        button.setCompoundDrawablePadding(dp(4));
        Drawable icon = activity.getDrawable(iconRes).mutate();
        icon.setTint(active ? primary : secondary);
        LayerDrawable pill = new LayerDrawable(new Drawable[]{round(active ? tonal : Color.TRANSPARENT, 16), icon});
        pill.setLayerInset(1,dp(17),dp(4),dp(17),dp(4));
        pill.setBounds(0,0,dp(58),dp(32));
        button.setCompoundDrawables(null,pill,null,null);
        button.setBackground(settingPressFeedback(14));
    }

    TextView settingLink(LinearLayout parent, String label, SettingIcon icon, Runnable action) {
        LinearLayout line = row(parent, 8);
        line.setMinimumHeight(dp(72));
        line.setPadding(0,dp(5),0,dp(5));
        line.setBackground(settingPressFeedback(12));
        android.widget.ImageView marker=new android.widget.ImageView(activity);
        marker.setImageDrawable(settingTile(icon,28,false));
        marker.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams markerParams=new LinearLayout.LayoutParams(dp(28),dp(28));
        markerParams.setMarginEnd(dp(14));
        line.addView(marker,markerParams);
        LinearLayout labels = column(line,0);
        stretch(labels);
        text(labels,label,17,ink,0);
        TextView value = text(labels,"",14,status,3);
        android.widget.ImageView next = new android.widget.ImageView(activity);
        next.setImageResource(R.drawable.ic_external);
        next.setColorFilter(activity.getColor(R.color.chevron));
        line.addView(next,new LinearLayout.LayoutParams(dp(20),dp(20)));
        line.setFocusable(true);
        line.setOnClickListener(v -> action.run());
        return value;
    }

    void permissionButton(Button button,String name,Boolean granted) {
        boolean done=Boolean.TRUE.equals(granted);
        String value=done?"  已允许":granted==null?"  待检查":"  去授权";
        android.text.SpannableString label=new android.text.SpannableString(name+value);
        label.setSpan(new android.text.style.ForegroundColorSpan(done?status:activity.getColor(R.color.warning)),
                name.length(),label.length(),android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        button.setText(label);
        secondaryStyle(button,done);
        button.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},
                new int[]{activity.getColor(R.color.disabled),ink}));
        endIcon(button,R.drawable.ic_external);
    }

    Button primary(LinearLayout parent, String label, Runnable action) {
        return button(parent, label, true, 12, action);
    }

    Button link(LinearLayout parent, String label, Runnable action) {
        return button(parent, label, false, 2, action);
    }

    void external(LinearLayout parent, String label, Runnable action) {
        Button link = link(parent, label, action);
        endIcon(link,R.drawable.ic_external);
    }

    LinearLayout disclosure(LinearLayout parent, String label, boolean open) {
        return disclosure(parent, label, open, null);
    }

    LinearLayout disclosure(LinearLayout parent, String label, boolean open, Runnable onOpen) {
        return disclosureRow(parent,label,null,false,open,onOpen);
    }

    private LinearLayout disclosureRow(LinearLayout parent,String label,SettingIcon icon,boolean large,boolean open,Runnable onOpen) {
        Button button = icon==null?link(parent,label,() -> {}):settingRow(parent,label,icon,large,() -> {});
        button.setTextColor(ink);
        button.setTextSize(17);
        LinearLayout content = column(parent, 0);
        content.setPadding(0, 0, 0, dp(10));
        if(icon!=null) settingsDivider(content,large,3);
        content.setTag(button);
        Drawable arrowGlyph=activity.getDrawable(R.drawable.ic_expand).mutate();
        arrowGlyph.setTint(activity.getColor(R.color.chevron));
        RotateDrawable arrow=new RotateDrawable();
        arrow.setDrawable(arrowGlyph);
        arrow.setFromDegrees(0f);
        arrow.setToDegrees(180f);
        arrow.setPivotX(.5f);
        arrow.setPivotY(.5f);
        arrow.setPivotXRelative(true);
        arrow.setPivotYRelative(true);
        arrow.setBounds(0,0,dp(20),dp(24));
        Drawable[] existing=button.getCompoundDrawablesRelative();
        button.setCompoundDrawablesRelative(existing[0],existing[1],arrow,existing[3]);
        arrow.setLevel(open?10000:0);
        content.setVisibility(open ? View.VISIBLE : View.GONE);
        button.setContentDescription(button.getText()+(open?"，已展开":"，已收起"));
        final ObjectAnimator[] rotation={null};
        button.setOnClickListener(v -> {
            boolean motion=UiMotion.allowed(button);
            // The newest tap always wins. Cancel only the decorative arrow motion;
            // logical content visibility changes immediately with no disappearing overlay.
            boolean expanded=content.getVisibility()!=View.VISIBLE;
            if(rotation[0]!=null) rotation[0].cancel();
            if(motion) {
                rotation[0]=ObjectAnimator.ofInt(arrow,"level",arrow.getLevel(),expanded?10000:0);
                rotation[0].setDuration(UiMotionPolicy.DISCLOSURE_MS);
                rotation[0].setInterpolator(UiMotion.easing());
                rotation[0].start();
            } else arrow.setLevel(expanded?10000:0);
            content.setVisibility(expanded?View.VISIBLE:View.GONE);
            button.setContentDescription(button.getText()+(expanded?"，已展开":"，已收起"));
            if (onOpen != null && expanded) onOpen.run();
        });
        return content;
    }

    void disclosureSummary(LinearLayout content,String title,String summary) {
        if(content==null || !(content.getTag() instanceof Button)) return;
        Button entry=(Button)content.getTag();
        String value=title+(summary.isEmpty()?"":"  · "+summary);
        entry.setText(value);
        entry.setContentDescription(value+(content.getVisibility()==View.VISIBLE?"，已展开":"，已收起"));
    }

    Switch toggle(LinearLayout parent, String label, boolean checked) {
        Switch toggle = new Switch(activity);
        toggle.setText(label);
        toggle.setBackground(settingPressFeedback(12));
        toggle.setTextColor(ink);
        toggle.setTextSize(17);
        toggle.setTypeface(Typeface.DEFAULT);
        toggle.setSwitchPadding(dp(12));
        toggle.setMinHeight(dp(56));
        toggle.setSwitchMinWidth(dp(48));
        toggle.setSplitTrack(false);
        toggle.setThumbTintList(null);
        toggle.setTrackTintList(null);
        GradientDrawable trackOn = round(activity.getColor(R.color.switch_on),16);
        GradientDrawable trackOff = round(activity.getColor(R.color.switch_off),16);
        GradientDrawable trackDisabled = round(activity.getColor(R.color.switch_disabled),16);
        for (GradientDrawable track : new GradientDrawable[]{trackOn,trackOff,trackDisabled}) track.setSize(dp(48),dp(28));
        StateListDrawable tracks = new StateListDrawable();
        tracks.addState(new int[]{-android.R.attr.state_enabled},trackDisabled);
        tracks.addState(new int[]{android.R.attr.state_checked},trackOn);
        tracks.addState(new int[]{},trackOff);
        GradientDrawable dot = round(activity.getColor(R.color.switch_thumb),20);
        dot.setSize(dp(20),dp(20));
        toggle.setTrackDrawable(tracks);
        toggle.setThumbDrawable(new InsetDrawable(dot,dp(4)));
        toggle.setChecked(checked);
        parent.addView(toggle, params(0));
        return toggle;
    }

    EditText digits(LinearLayout parent, String hint, int length) {
        EditText field = new EditText(activity);
        field.setHint(hint);
        field.setHintTextColor(secondary);
        field.setTextSize(length == 6 ? 24 : 16);
        field.setTextColor(ink);
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI
                | EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        field.setSaveEnabled(false);
        if (Build.VERSION.SDK_INT >= 26) {
            field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        }
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(length)});
        field.setGravity(Gravity.CENTER);
        if (length == 6) {
            field.setTypeface(Typeface.MONOSPACE);
            field.setLetterSpacing(0.20f);
            field.setContentDescription("六位配对码");
        }
        field.setMinHeight(dp(length == 6 ? 58 : 48));
        field.setPadding(dp(8), dp(8), dp(8), dp(8));
        GradientDrawable focus = round(surface, 12);
        focus.setStroke(dp(2), primary);
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused}, focus);
        states.addState(new int[]{}, round(page, 12));
        field.setBackgroundTintList(null);
        field.setBackground(states);
        parent.addView(field, params(8));
        return field;
    }
}
