package com.example.mycontacts.provider;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.mycontacts.database.ContactDatabase;
import com.example.mycontacts.database.ContactDao;
import com.example.mycontacts.model.Contact;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ContactContentProvider extends ContentProvider {
    
    public static final String AUTHORITY = "com.example.mycontacts.provider";
    public static final String PATH_CONTACTS = "contacts";
    public static final Uri CONTENT_URI = Uri.parse("content://" + AUTHORITY + "/" + PATH_CONTACTS);
    
    // Column names for the cursor
    public static final String COLUMN_ID = "id";
    public static final String COLUMN_NAME = "name";
    public static final String COLUMN_PHONE = "phone_number";
    public static final String COLUMN_TIMESTAMP = "timestamp";
    
    private static final int CONTACTS = 1;
    private static final int CONTACT_ID = 2;
    
    private static final UriMatcher uriMatcher = new UriMatcher(UriMatcher.NO_MATCH);
    
    static {
        uriMatcher.addURI(AUTHORITY, PATH_CONTACTS, CONTACTS);
        uriMatcher.addURI(AUTHORITY, PATH_CONTACTS + "/#", CONTACT_ID);
    }
    
    private ContactDao contactDao;
    private ExecutorService executor;

    @Override
    public boolean onCreate() {
        ContactDatabase database = ContactDatabase.getDatabase(getContext());
        contactDao = database.contactDao();
        executor = Executors.newSingleThreadExecutor();
        return true;
    }

    @Nullable
    @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] projection, 
                       @Nullable String selection, @Nullable String[] selectionArgs, 
                       @Nullable String sortOrder) {
        
        int match = uriMatcher.match(uri);
        
        try {
            Future<Cursor> future = executor.submit(() -> {
                switch (match) {
                    case CONTACTS:
                        return getAllContactsCursor();
                    case CONTACT_ID:
                        long id = ContentUris.parseId(uri);
                        return getContactByIdCursor(String.valueOf(id));
                    default:
                        throw new IllegalArgumentException("Unknown URI: " + uri);
                }
            });
            
            return future.get();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
    
    private Cursor getAllContactsCursor() {
        List<Contact> contacts = contactDao.getAllContactsSync();
        
        MatrixCursor cursor = new MatrixCursor(new String[]{
            COLUMN_ID, COLUMN_NAME, COLUMN_PHONE, COLUMN_TIMESTAMP
        });
        
        for (Contact contact : contacts) {
            cursor.addRow(new Object[]{
                contact.getId(),
                contact.getName(),
                contact.getPhoneNumber(),
                contact.getTimestamp()
            });
        }
        
        return cursor;
    }
    
    private Cursor getContactByIdCursor(String id) {
        Contact contact = contactDao.getContactById(id);
        
        MatrixCursor cursor = new MatrixCursor(new String[]{
            COLUMN_ID, COLUMN_NAME, COLUMN_PHONE, COLUMN_TIMESTAMP
        });
        
        if (contact != null) {
            cursor.addRow(new Object[]{
                contact.getId(),
                contact.getName(),
                contact.getPhoneNumber(),
                contact.getTimestamp()
            });
        }
        
        return cursor;
    }

    @Nullable
    @Override
    public String getType(@NonNull Uri uri) {
        int match = uriMatcher.match(uri);
        switch (match) {
            case CONTACTS:
                return "vnd.android.cursor.dir/" + AUTHORITY + "." + PATH_CONTACTS;
            case CONTACT_ID:
                return "vnd.android.cursor.item/" + AUTHORITY + "." + PATH_CONTACTS;
            default:
                throw new IllegalArgumentException("Unknown URI: " + uri);
        }
    }

    @Nullable
    @Override
    public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) {
        // Read-only provider for security reasons
        throw new UnsupportedOperationException("Insert not supported");
    }

    @Override
    public int delete(@NonNull Uri uri, @Nullable String selection, 
                     @Nullable String[] selectionArgs) {
        // Read-only provider for security reasons
        throw new UnsupportedOperationException("Delete not supported");
    }

    @Override
    public int update(@NonNull Uri uri, @Nullable ContentValues values, 
                     @Nullable String selection, @Nullable String[] selectionArgs) {
        // Read-only provider for security reasons
        throw new UnsupportedOperationException("Update not supported");
    }
}
