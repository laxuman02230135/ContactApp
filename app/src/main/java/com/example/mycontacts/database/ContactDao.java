    package com.example.mycontacts.database;

    import androidx.lifecycle.LiveData;
    import androidx.room.Dao;
    import androidx.room.Delete;
    import androidx.room.Insert;
    import androidx.room.OnConflictStrategy;
    import androidx.room.Query;
    import androidx.room.Update;

    import com.example.mycontacts.model.Contact;

    import java.util.List;

    @Dao
    public interface ContactDao {

        @Query("SELECT * FROM contacts ORDER BY name ASC")
        LiveData<List<Contact>> getAllContacts();

        @Query("SELECT * FROM contacts ORDER BY name ASC")
        List<Contact> getAllContactsSync();

        @Query("SELECT * FROM contacts WHERE synced = 0")
        List<Contact> getUnsyncedContacts();

        @Query("SELECT * FROM contacts WHERE id = :id")
        Contact getContactById(String id);

        @Insert(onConflict = OnConflictStrategy.REPLACE)
        void insert(Contact contact);

        @Insert(onConflict = OnConflictStrategy.REPLACE)
        void insertAll(List<Contact> contacts);

        @Update
        void update(Contact contact);

        @Delete
        void delete(Contact contact);

        @Query("DELETE FROM contacts")
        void deleteAll();

        @Query("UPDATE contacts SET synced = 1 WHERE id = :id")
        void markAsSynced(String id);

        @Query("SELECT COUNT(*) FROM contacts")
        int getContactCount();
    }
