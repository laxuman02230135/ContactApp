package com.example.mycontacts.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.mycontacts.R;
import com.example.mycontacts.model.Contact;

import java.util.ArrayList;
import java.util.List;

public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.ContactViewHolder> {
    
    private List<Contact> contacts = new ArrayList<>();
    private OnContactClickListener listener;

    public interface OnContactClickListener {
        void onContactClick(Contact contact);
        void onContactLongClick(Contact contact);
    }

    public void setOnContactClickListener(OnContactClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ContactViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_contact, parent, false);
        return new ContactViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull ContactViewHolder holder, int position) {
        Contact contact = contacts.get(position);
        holder.bind(contact);
    }

    @Override
    public int getItemCount() {
        return contacts.size();
    }

    public void setContacts(List<Contact> contacts) {
        this.contacts = contacts;
        notifyDataSetChanged();
    }

    public class ContactViewHolder extends RecyclerView.ViewHolder {
        private TextView tvContactName;
        private TextView tvContactPhone;
        private ImageView ivContactIcon;
        private ImageView ivSyncStatus;

        public ContactViewHolder(@NonNull View itemView) {
            super(itemView);
            tvContactName = itemView.findViewById(R.id.tvContactName);
            tvContactPhone = itemView.findViewById(R.id.tvContactPhone);
            ivContactIcon = itemView.findViewById(R.id.ivContactIcon);
            ivSyncStatus = itemView.findViewById(R.id.ivSyncStatus);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener.onContactClick(contacts.get(position));
                }
            });

            itemView.setOnLongClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener.onContactLongClick(contacts.get(position));
                    return true;
                }
                return false;
            });
        }

        public void bind(Contact contact) {
            tvContactName.setText(contact.getName());
            tvContactPhone.setText(contact.getPhoneNumber());
            
            // Show sync status
            if (contact.isSynced()) {
                ivSyncStatus.setVisibility(View.GONE);
            } else {
                ivSyncStatus.setVisibility(View.VISIBLE);
            }
            
            // Set first letter of name as icon background
            String firstLetter = contact.getName().isEmpty() ? "?" : 
                contact.getName().substring(0, 1).toUpperCase();
            // You can customize this further with different colors based on the letter
        }
    }
}
