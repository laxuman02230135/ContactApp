package com.example.mycontacts;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mycontacts.adapter.ContactAdapter;
import com.example.mycontacts.model.Contact;
import com.example.mycontacts.viewmodel.ContactViewModel;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

public class MainActivity extends AppCompatActivity implements ContactAdapter.OnContactClickListener {

    private ContactViewModel contactViewModel;
    private ContactAdapter contactAdapter;
    private RecyclerView recyclerView;
    private FloatingActionButton fabAddContact;
    private View tvEmptyState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupToolbar();
        setupRecyclerView();
        setupViewModel();
        setupFAB();
    }

    private void initViews() {
        recyclerView = findViewById(R.id.recyclerViewContacts);
        fabAddContact = findViewById(R.id.fabAddContact);
        tvEmptyState = findViewById(R.id.tvEmptyState);
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
    }

    private void setupRecyclerView() {
        contactAdapter = new ContactAdapter();
        contactAdapter.setOnContactClickListener(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(contactAdapter);
    }

    private void setupViewModel() {
        contactViewModel = new ViewModelProvider(this).get(ContactViewModel.class);
        
        contactViewModel.getAllContacts().observe(this, contacts -> {
            contactAdapter.setContacts(contacts);
            
            // Show/hide empty state
            if (contacts == null || contacts.isEmpty()) {
                tvEmptyState.setVisibility(View.VISIBLE);
                recyclerView.setVisibility(View.GONE);
            } else {
                tvEmptyState.setVisibility(View.GONE);
                recyclerView.setVisibility(View.VISIBLE);
            }
        });

        // Sync from Firebase when app starts
        contactViewModel.syncFromFirebase();
    }

    private void setupFAB() {
        fabAddContact.setOnClickListener(v -> showAddContactDialog());
    }

    private void showAddContactDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_contact, null);
        
        TextInputEditText etName = dialogView.findViewById(R.id.etContactName);
        TextInputEditText etPhone = dialogView.findViewById(R.id.etContactPhone);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        dialogView.findViewById(R.id.btnCancel).setOnClickListener(v -> dialog.dismiss());
        
        dialogView.findViewById(R.id.btnSave).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();

            if (validateInput(name, phone)) {
                contactViewModel.insert(name, phone);
                dialog.dismiss();
                Toast.makeText(this, "Contact added successfully", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    private boolean validateInput(String name, String phone) {
        if (name.isEmpty()) {
            Toast.makeText(this, "Please enter a name", Toast.LENGTH_SHORT).show();
            return false;
        }
        
        if (phone.isEmpty()) {
            Toast.makeText(this, "Please enter a phone number", Toast.LENGTH_SHORT).show();
            return false;
        }
        
        return true;
    }

    @Override
    public void onContactClick(Contact contact) {
        // Handle contact click - you can add edit functionality here
        Toast.makeText(this, "Clicked: " + contact.getName(), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onContactLongClick(Contact contact) {
        // Handle long click - show delete option
        new AlertDialog.Builder(this)
                .setTitle("Delete Contact")
                .setMessage("Are you sure you want to delete " + contact.getName() + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    contactViewModel.delete(contact);
                    Toast.makeText(this, "Contact deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Sync any unsynced contacts when app resumes
        contactViewModel.syncUnsyncedContacts();
    }
}