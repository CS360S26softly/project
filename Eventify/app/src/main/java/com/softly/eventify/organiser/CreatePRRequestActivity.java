package com.softly.eventify.organiser;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.softly.eventify.R;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.model.FirestorePRRequest;
import com.softly.eventify.service.FirestoreEventRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Organiser activity for submitting a new PR (Purchase Request) for admin approval.
 * Allows linking to an approved upcoming event or submitting as General.
 */
public class CreatePRRequestActivity extends AppCompatActivity {

    public static final String EXTRA_PR_ID = "extra_pr_id";

    // ── Views ─────────────────────────────────────────────────────────────────

    private TextInputLayout   tilPurpose, tilVendorName, tilPocEmail;
    private TextInputEditText etPurpose, etVendorName, etPocEmail;
    private AutoCompleteTextView actvLinkedEvent;
    private LinearLayout      llItemsContainer;
    private TextView          tvItemsError;
    private MaterialButton    btnAddItem, btnSubmit, btnCancel;

    // ── State ─────────────────────────────────────────────────────────────────

    private static final String GENERAL_LABEL = "General (no specific event)";

    private final List<String> eventIds    = new ArrayList<>();
    private final List<String> eventTitles = new ArrayList<>();

    private boolean editMode       = false;
    private String  prId           = null;
    private String  originalStatus = "PENDING";

    private final FirestoreEventRepository repository = FirestoreEventRepository.getInstance();

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.organiser_activity_create_pr_request);

        bindViews();
        setupButtons();
        loadApprovedEvents();

        prId     = getIntent().getStringExtra(EXTRA_PR_ID);
        editMode = prId != null;

        if (editMode) {
            loadPRForEditing();
        } else {
            addItemRow("", 0);
        }
    }

    // ── View binding ──────────────────────────────────────────────────────────

    private void bindViews() {
        tilPurpose    = findViewById(R.id.tilPurpose);
        tilVendorName = findViewById(R.id.tilVendorName);
        tilPocEmail   = findViewById(R.id.tilPocEmail);

        etPurpose    = findViewById(R.id.etPurpose);
        etVendorName = findViewById(R.id.etVendorName);
        etPocEmail   = findViewById(R.id.etPocEmail);

        actvLinkedEvent  = findViewById(R.id.actvLinkedEvent);
        llItemsContainer = findViewById(R.id.llItemsContainer);
        tvItemsError     = findViewById(R.id.tvItemsError);
        btnAddItem       = findViewById(R.id.btnAddItem);
        btnSubmit        = findViewById(R.id.btnSubmit);
        btnCancel        = findViewById(R.id.btnCancel);
    }

    private void setupButtons() {
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnCancel.setOnClickListener(v -> finish());
        btnAddItem.setOnClickListener(v -> addItemRow("", 0));
        btnSubmit.setOnClickListener(v -> submitPR());
    }

    // ── Dynamic item rows ─────────────────────────────────────────────────────

    private void addItemRow(String name, double amount) {
        View row = LayoutInflater.from(this)
                .inflate(R.layout.organiser_item_pr_item_row, llItemsContainer, false);

        TextInputLayout   tilItem       = row.findViewById(R.id.tilItem);
        TextInputLayout   tilItemAmount = row.findViewById(R.id.tilItemAmount);
        ImageButton       btnRemove     = row.findViewById(R.id.btnRemoveItem);

        if (!TextUtils.isEmpty(name) && tilItem.getEditText() != null) {
            tilItem.getEditText().setText(name);
        }
        if (amount > 0 && tilItemAmount.getEditText() != null) {
            tilItemAmount.getEditText().setText(
                    amount == (long) amount
                            ? String.valueOf((long) amount)
                            : String.valueOf(amount));
        }

        btnRemove.setOnClickListener(v -> {
            if (llItemsContainer.getChildCount() > 1) {
                llItemsContainer.removeView(row);
            } else {
                Toast.makeText(this, "At least one item is required", Toast.LENGTH_SHORT).show();
            }
        });

        llItemsContainer.addView(row);
    }

    /** Reads item rows from the container via TextInputLayout.getEditText() for reliable text access. */
    private List<FirestorePRRequest.PRItem> collectItems() {
        List<FirestorePRRequest.PRItem> items = new ArrayList<>();
        for (int i = 0; i < llItemsContainer.getChildCount(); i++) {
            View            row           = llItemsContainer.getChildAt(i);
            TextInputLayout tilItem       = row.findViewById(R.id.tilItem);
            TextInputLayout tilItemAmount = row.findViewById(R.id.tilItemAmount);

            String itemName = "";
            if (tilItem != null && tilItem.getEditText() != null) {
                itemName = tilItem.getEditText().getText().toString().trim();
            }

            double itemAmt = 0;
            if (tilItemAmount != null && tilItemAmount.getEditText() != null) {
                String amtStr = tilItemAmount.getEditText().getText().toString().trim();
                try { itemAmt = Double.parseDouble(amtStr); } catch (NumberFormatException ignored) {}
            }

            items.add(new FirestorePRRequest.PRItem(itemName, itemAmt));
        }
        return items;
    }

    private double sumItems(List<FirestorePRRequest.PRItem> items) {
        double total = 0;
        for (FirestorePRRequest.PRItem item : items) total += item.getAmount();
        return total;
    }

    // ── Load approved upcoming events for dropdown ────────────────────────────

    private void loadApprovedEvents() {
        repository.getAllEvents(new FirestoreEventRepository.OnEventsLoadedCallback() {
            @Override
            public void onSuccess(List<FirestoreEvent> events) {
                eventIds.clear();
                eventTitles.clear();

                eventIds.add("");
                eventTitles.add(GENERAL_LABEL);

                long now = System.currentTimeMillis();
                for (FirestoreEvent e : events) {
                    if ("APPROVED".equalsIgnoreCase(e.getStatus())
                            && e.getDateEpoch() > now) {
                        eventIds.add(e.getId());
                        eventTitles.add(e.getTitle() != null ? e.getTitle() : "Untitled Event");
                    }
                }

                ArrayAdapter<String> adapter = new ArrayAdapter<>(
                        CreatePRRequestActivity.this,
                        R.layout.list_item_dropdown,
                        eventTitles);
                actvLinkedEvent.setAdapter(adapter);

                if (!editMode) {
                    actvLinkedEvent.setText(GENERAL_LABEL, false);
                }
            }

            @Override
            public void onFailure(String message) {
                eventIds.add("");
                eventTitles.add(GENERAL_LABEL);
                actvLinkedEvent.setText(GENERAL_LABEL, false);
            }
        });
    }

    // ── Edit-mode: load existing PR ───────────────────────────────────────────

    private void loadPRForEditing() {
        btnSubmit.setEnabled(false);
        btnSubmit.setText("Save Changes");

        repository.getPRRequestById(prId, new FirestoreEventRepository.OnPRRequestLoadedCallback() {
            @Override
            public void onSuccess(FirestorePRRequest pr) {
                originalStatus = pr.getStatus() != null ? pr.getStatus() : "PENDING";
                prefillForm(pr);
                btnSubmit.setEnabled(true);
            }

            @Override
            public void onFailure(String message) {
                Toast.makeText(CreatePRRequestActivity.this,
                        "Failed to load PR request.", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void prefillForm(FirestorePRRequest pr) {
        etPurpose.setText(pr.getPurpose());
        etVendorName.setText(pr.getVendorName());
        etPocEmail.setText(pr.getPointOfContactEmail());

        List<FirestorePRRequest.PRItem> items = pr.getRequestedItems();
        if (items != null && !items.isEmpty()) {
            for (FirestorePRRequest.PRItem item : items) {
                addItemRow(item.getName() != null ? item.getName() : "", item.getAmount());
            }
        } else {
            addItemRow("", 0);
        }

        actvLinkedEvent.post(() -> {
            if (pr.hasLinkedEvent()) {
                int idx = eventIds.indexOf(pr.getLinkedEventId());
                if (idx >= 0) {
                    actvLinkedEvent.setText(eventTitles.get(idx), false);
                } else {
                    actvLinkedEvent.setText(pr.getLinkedEventTitle() != null
                            ? pr.getLinkedEventTitle() : GENERAL_LABEL, false);
                }
            } else {
                actvLinkedEvent.setText(GENERAL_LABEL, false);
            }
        });
    }

    // ── Form submission ───────────────────────────────────────────────────────

    private void submitPR() {
        if (!validateForm()) return;

        btnSubmit.setEnabled(false);

        String selectedTitle = actvLinkedEvent.getText() != null
                ? actvLinkedEvent.getText().toString().trim() : "";
        int idx = eventTitles.indexOf(selectedTitle);
        String linkedEventId    = (idx > 0) ? eventIds.get(idx) : "";
        String linkedEventTitle = (idx > 0) ? eventTitles.get(idx) : "General";

        List<FirestorePRRequest.PRItem> items = collectItems();
        double totalAmount = sumItems(items);

        List<Map<String, Object>> itemMaps = new ArrayList<>();
        for (FirestorePRRequest.PRItem item : items) {
            Map<String, Object> m = new HashMap<>();
            m.put("name",   item.getName());
            m.put("amount", item.getAmount());
            itemMaps.add(m);
        }

        OrganiserSession session = OrganiserSession.getInstance();

        Map<String, Object> data = new HashMap<>();
        data.put("purpose",             getText(etPurpose));
        data.put("requestedItems",      itemMaps);
        data.put("amount",              totalAmount);
        data.put("vendorName",          getText(etVendorName));
        data.put("pointOfContactEmail", getText(etPocEmail));
        data.put("linkedEventId",       linkedEventId);
        data.put("linkedEventTitle",    linkedEventTitle);
        data.put("organiserUid",        session.getUid());
        data.put("organiserEmail",      session.getEmail());
        data.put("organiserName",       session.getUsername());
        data.put("department",          session.getDepartment());
        if (session.isDelegateMode()) {
            data.put("delegateStudentUid",  session.getDelegateStudentUid());
            data.put("delegateStudentName", session.getDelegateStudentName());
        }

        if (editMode) {
            data.put("status", originalStatus);
            repository.updatePRRequest(prId, data, new FirestoreEventRepository.OnWriteCallback() {
                @Override public void onSuccess(String id) {
                    Toast.makeText(CreatePRRequestActivity.this,
                            "PR request updated.", Toast.LENGTH_SHORT).show();
                    finish();
                }
                @Override public void onFailure(String message) {
                    btnSubmit.setEnabled(true);
                    Toast.makeText(CreatePRRequestActivity.this,
                            "Failed to update: " + message, Toast.LENGTH_LONG).show();
                }
            });
        } else {
            data.put("status",    "PENDING");
            data.put("createdAt", System.currentTimeMillis());
            repository.createPRRequest(data, new FirestoreEventRepository.OnWriteCallback() {
                @Override public void onSuccess(String id) {
                    Toast.makeText(CreatePRRequestActivity.this,
                            "PR request submitted for approval!", Toast.LENGTH_SHORT).show();
                    finish();
                }
                @Override public void onFailure(String message) {
                    btnSubmit.setEnabled(true);
                    Toast.makeText(CreatePRRequestActivity.this,
                            "Failed to submit: " + message, Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    // ── Validation ────────────────────────────────────────────────────────────

    private boolean validateForm() {
        boolean valid = true;

        if (TextUtils.isEmpty(getText(etPurpose))) {
            tilPurpose.setError("Purpose is required");
            valid = false;
        } else { tilPurpose.setError(null); }

        List<FirestorePRRequest.PRItem> items = collectItems();
        boolean hasValidItem = false;
        for (FirestorePRRequest.PRItem item : items) {
            if (!TextUtils.isEmpty(item.getName()) && item.getAmount() > 0) {
                hasValidItem = true;
                break;
            }
        }
        if (!hasValidItem) {
            tvItemsError.setText("Add at least one item with name and amount");
            tvItemsError.setVisibility(View.VISIBLE);
            valid = false;
        } else {
            tvItemsError.setVisibility(View.GONE);
        }

        if (TextUtils.isEmpty(getText(etVendorName))) {
            tilVendorName.setError("Vendor name is required");
            valid = false;
        } else { tilVendorName.setError(null); }

        String email = getText(etPocEmail);
        if (TextUtils.isEmpty(email)) {
            tilPocEmail.setError("Contact email is required");
            valid = false;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilPocEmail.setError("Enter a valid email address");
            valid = false;
        } else { tilPocEmail.setError(null); }

        return valid;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String getText(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
