package com.example.mycontacts.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import com.example.mycontacts.model.Contact;
import com.example.mycontacts.repository.ContactRepository;

import java.util.List;
import java.util.UUID;

public class ContactViewModel extends AndroidViewModel {
    private ContactRepository repository;
    private LiveData<List<Contact>> allContacts;

    public ContactViewModel(@NonNull Application application) {
        super(application);
        repository = new ContactRepository(application);
        allContacts = repository.getAllContacts();
    }

    public LiveData<List<Contact>> getAllContacts() {
        return allContacts;
    }

    public void insert(String name, String phoneNumber) {
        String id = UUID.randomUUID().toString();
        Contact contact = new Contact(id, name, phoneNumber);
        repository.insert(contact);
    }

    public void update(Contact contact) {
        repository.update(contact);
    }

    public void delete(Contact contact) {
        repository.delete(contact);
    }

    public void syncFromFirebase() {
        repository.syncFromFirebase();
    }

    public void syncUnsyncedContacts() {
        repository.syncUnsyncedContacts();
    }
}
