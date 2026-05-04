package com.softly.eventify.organiser.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.softly.eventify.R;

import java.util.List;
import java.util.Map;

/**
 * Adapter for organiser delegate assignments shown in profile/delegation management flows.
 * Renders delegate identity and provides revoke callbacks to the host controller.
 *
 * Outstanding issue: delegates are represented as raw maps; a typed model would improve safety.
 */
public class DelegateAdapter extends RecyclerView.Adapter<DelegateAdapter.ViewHolder> {

    public interface OnRevokeClickListener {
        void onRevoke(Map<String, Object> delegate);
    }

    private final List<Map<String, Object>> delegates;
    private final OnRevokeClickListener     revokeListener;

    public DelegateAdapter(List<Map<String, Object>> delegates, OnRevokeClickListener revokeListener) {
        this.delegates      = delegates;
        this.revokeListener = revokeListener;
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.organiser_item_delegate, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Map<String, Object> d = delegates.get(position);
        String name  = d.containsKey("studentName") ? (String) d.get("studentName") : "";
        String email = d.containsKey("email")        ? (String) d.get("email")        : "";
        h.tvName.setText(name != null && !name.isEmpty() ? name : email);
        h.tvEmail.setText(email);
        h.btnRevoke.setOnClickListener(v -> revokeListener.onRevoke(d));
    }

    @Override public int getItemCount() { return delegates.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView    tvName, tvEmail;
        ImageButton btnRevoke;
        ViewHolder(@NonNull View v) {
            super(v);
            tvName    = v.findViewById(R.id.tvDelegateName);
            tvEmail   = v.findViewById(R.id.tvDelegateEmail);
            btnRevoke = v.findViewById(R.id.btnRevokeDelegate);
        }
    }
}
