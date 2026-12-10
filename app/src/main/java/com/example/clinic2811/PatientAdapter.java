package com.example.clinic2811;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class PatientAdapter extends RecyclerView.Adapter<PatientAdapter.PatientViewHolder> {

    private List<Patient> patientList;
    private OnPatientClickListener listener;

    public interface OnPatientClickListener {
        void onPatientClick(Patient patient);
    }

    public PatientAdapter(List<Patient> patientList, OnPatientClickListener listener) {
        this.patientList = patientList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public PatientViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_patient, parent, false);
        return new PatientViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PatientViewHolder holder, int position) {
        Patient patient = patientList.get(position);
        holder.tvPatientIdName.setText(patient.getPatientId() + " - " + patient.getFullName());
        holder.tvDetails.setText(patient.getGender() + " | Age: " + patient.getAge() + " | Ward: " + patient.getWard());
        holder.tvPhone.setText("Phone: " + patient.getPhone());

        if (patient.isAdmitted()) {
            holder.tvAdmittedStatus.setText("ADMITTED");
            holder.tvAdmittedStatus.setTextColor(Color.parseColor("#D32F2F"));
        } else {
            holder.tvAdmittedStatus.setText("DISCHARGED");
            holder.tvAdmittedStatus.setTextColor(Color.parseColor("#388E3C"));
        }

        holder.itemView.setOnClickListener(v -> listener.onPatientClick(patient));
    }

    @Override
    public int getItemCount() {
        return patientList.size();
    }

    static class PatientViewHolder extends RecyclerView.ViewHolder {
        TextView tvPatientIdName, tvAdmittedStatus, tvDetails, tvPhone;

        public PatientViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPatientIdName = itemView.findViewById(R.id.tvPatientIdName);
            tvAdmittedStatus = itemView.findViewById(R.id.tvAdmittedStatus);
            tvDetails = itemView.findViewById(R.id.tvDetails);
            tvPhone = itemView.findViewById(R.id.tvPhone);
        }
    }
}