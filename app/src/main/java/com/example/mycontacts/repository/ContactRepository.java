package com.example.mycontacts.repository;

import android.app.Application;
import android.util.Log;
import androidx.lifecycle.LiveData;
import com.example.mycontacts.database.ContactDao;
import com.example.mycontacts.database.ContactDatabase;
import com.example.mycontacts.model.Contact;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ContactRepository {
    private static final String TAG = "ContactRepository";
    private ContactDao contactDao;
    private LiveData<List<Contact>> allContacts;
    private DatabaseReference firebaseRef;
    private ExecutorService executor;

    public ContactRepository(Application application) {
        ContactDatabase database = ContactDatabase.getDatabase(application);
        contactDao = database.contactDao();
        allContacts = contactDao.getAllContacts();
        
        try {
            // Initialize Firebase Database with explicit URL if needed
            FirebaseDatabase firebaseDatabase = FirebaseDatabase.getInstance();
            firebaseRef = firebaseDatabase.getReference("contacts");
            Log.d(TAG, "Firebase reference initialized: " + firebaseRef.toString());
            Log.d(TAG, "Firebase Database URL: " + firebaseDatabase.getApp().getOptions().getDatabaseUrl());
            executor = Executors.newFixedThreadPool(4);
            
            // Set up Firebase listener for real-time sync
            setupFirebaseListener();
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize Firebase", e);
            Log.e(TAG, "Make sure Firebase Realtime Database is enabled in your Firebase console");
        }
    }

    public LiveData<List<Contact>> getAllContacts() {
        return allContacts;
    }

    public void insert(Contact contact) {
        executor.execute(() -> {
            Log.d(TAG, "Inserting contact: " + contact.toString());
            contactDao.insert(contact);
            Log.d(TAG, "Contact inserted to local database, now syncing to Firebase");
            // Sync to Firebase
            syncToFirebase(contact);
        });
    }

    public void update(Contact contact) {
        executor.execute(() -> {
            contactDao.update(contact);
            syncToFirebase(contact);
        });
    }

    public void delete(Contact contact) {
        executor.execute(() -> {
            contactDao.delete(contact);
            // Remove from Firebase
            if (firebaseRef != null && contact.getId() != null && !contact.getId().isEmpty()) {
                firebaseRef.child(contact.getId()).removeValue()
                        .addOnSuccessListener(aVoid -> Log.d(TAG, "Successfully deleted contact from Firebase: " + contact.getName()))
                        .addOnFailureListener(e -> Log.e(TAG, "Failed to delete contact from Firebase: " + contact.getName(), e));
            }
        });
    }

    private void syncToFirebase(Contact contact) {
        if (firebaseRef == null) {
            Log.e(TAG, "Firebase reference is null, cannot sync contact");
            return;
        }
        
        if (contact.getId() == null || contact.getId().isEmpty()) {
            Log.e(TAG, "Contact ID is null or empty, cannot sync to Firebase: " + contact.getName());
            return;
        }
        
        Log.d(TAG, "Syncing contact to Firebase: " + contact.getName() + " with ID: " + contact.getId());
        firebaseRef.child(contact.getId()).setValue(contact)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Successfully synced contact: " + contact.getName() + " to Firebase");
                    // Mark as synced in local database
                    executor.execute(() -> contactDao.markAsSynced(contact.getId()));
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to sync contact: " + contact.getName() + " to Firebase", e);
                });
    }

    public void syncFromFirebase() {
        if (firebaseRef == null) {
            Log.e(TAG, "Cannot sync from Firebase - reference is null");
            return;
        }
        
        Log.d(TAG, "Performing one-time sync from Firebase");
        firebaseRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                Log.d(TAG, "One-time sync: processing " + dataSnapshot.getChildrenCount() + " contacts");
                executor.execute(() -> {
                    for (DataSnapshot contactSnapshot : dataSnapshot.getChildren()) {
                        try {
                            Contact firebaseContact = contactSnapshot.getValue(Contact.class);
                            if (firebaseContact != null && isValidContact(firebaseContact)) {
                                Contact localContact = contactDao.getContactById(firebaseContact.getId());
                                if (localContact == null || firebaseContact.getTimestamp() > localContact.getTimestamp()) {
                                    firebaseContact.setSynced(true);
                                    contactDao.insert(firebaseContact);
                                    Log.d(TAG, "Synced contact from Firebase: " + firebaseContact.getName());
                                }
                            } else {
                                Log.w(TAG, "Invalid contact data in one-time sync, skipping: " + contactSnapshot.getKey());
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing contact in one-time sync: " + contactSnapshot.getKey(), e);
                        }
                    }
                });
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Log.e(TAG, "One-time sync cancelled", databaseError.toException());
            }
        });
    }

    private void setupFirebaseListener() {
        if (firebaseRef == null) {
            Log.e(TAG, "Cannot setup Firebase listener - reference is null");
            return;
        }
        
        Log.d(TAG, "Setting up Firebase real-time listener");
        firebaseRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                Log.d(TAG, "Firebase data changed, processing " + dataSnapshot.getChildrenCount() + " contacts");
                executor.execute(() -> {
                    for (DataSnapshot contactSnapshot : dataSnapshot.getChildren()) {
                        try {
                            Contact firebaseContact = contactSnapshot.getValue(Contact.class);
                            if (firebaseContact != null && isValidContact(firebaseContact)) {
                                Contact localContact = contactDao.getContactById(firebaseContact.getId());
                                if (localContact == null || firebaseContact.getTimestamp() > localContact.getTimestamp()) {
                                    firebaseContact.setSynced(true);
                                    contactDao.insert(firebaseContact);
                                    Log.d(TAG, "Updated local contact from Firebase: " + firebaseContact.getName());
                                }
                            } else {
                                Log.w(TAG, "Invalid contact data from Firebase, skipping: " + contactSnapshot.getKey());
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing contact from Firebase: " + contactSnapshot.getKey(), e);
                            // Skip this contact and continue with others
                        }
                    }
                });
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Log.e(TAG, "Firebase listener cancelled", databaseError.toException());
            }
        });
    }

    private boolean isValidContact(Contact contact) {
        return contact.getId() != null && !contact.getId().isEmpty() &&
               contact.getName() != null && !contact.getName().trim().isEmpty() &&
               contact.getPhoneNumber() != null && !contact.getPhoneNumber().trim().isEmpty();
    }

    public void syncUnsyncedContacts() {
        executor.execute(() -> {
            List<Contact> unsyncedContacts = contactDao.getUnsyncedContacts();
            for (Contact contact : unsyncedContacts) {
                syncToFirebase(contact);
            }
        });
    }
}
