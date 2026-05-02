package com.softly.eventify.student.dialog;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.softly.eventify.R;
import com.softly.eventify.student.model.StallItem;

/**
 * Dialog fragment displaying the full details of a stall.
 */
public class StallDetailDialog extends DialogFragment {

    private static final String ARG_NAME  = "name";
    private static final String ARG_DESC  = "desc";
    private static final String ARG_LOC   = "loc";
    private static final String ARG_HOURS = "hours";

    public static StallDetailDialog newInstance(StallItem stall) {
        StallDetailDialog d = new StallDetailDialog();
        Bundle args = new Bundle();
        args.putString(ARG_NAME,  stall.stallName);
        args.putString(ARG_DESC,  stall.description);
        args.putString(ARG_LOC,   stall.location);
        args.putString(ARG_HOURS, stall.hours);
        d.setArguments(args);
        return d;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        if (dialog.getWindow() != null) {
            dialog.getWindow().requestFeature(Window.FEATURE_NO_TITLE);
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.student_dialog_stall_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        if (args == null) { dismiss(); return; }

        ((TextView) view.findViewById(R.id.tvStallName)).setText(args.getString(ARG_NAME));
        ((TextView) view.findViewById(R.id.tvDescription)).setText(args.getString(ARG_DESC));
        ((TextView) view.findViewById(R.id.tvLocation)).setText(args.getString(ARG_LOC));
        ((TextView) view.findViewById(R.id.tvHours)).setText(args.getString(ARG_HOURS));

        view.findViewById(R.id.btnClose).setOnClickListener(v -> dismiss());
    }

    @Override
    public void onStart() {
        super.onStart();
        // Make the dialog fill ~88% of screen width and appear centered
        if (getDialog() != null && getDialog().getWindow() != null) {
            int width = (int) (requireContext().getResources().getDisplayMetrics().widthPixels * 0.88);
            getDialog().getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }
}
