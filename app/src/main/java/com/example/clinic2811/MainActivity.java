package com.example.clinic2811;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private EditText etPatientId, etFullName, etAge, etPhone;
    private RadioGroup rgGender;
    private RadioButton rbFemale, rbMale;
    private Spinner spWard, spFilterWard;
    private SwitchCompat swAdmitted, swFilterAdmitted;
    private Button btnSearch, btnRegister, btnUpdate, btnDelete, btnClear;
    private RecyclerView rvPatients;

    private FirebaseFirestore db;
    private CollectionReference patientsRef;
    private ListenerRegistration firestoreListener;

    private List<Patient> patientList;
    private PatientAdapter adapter;

    private final String[] wards = {"Outpatient", "Maternity", "Paediatrics", "Surgical"};
    private final String[] filterWards = {"All Wards", "Outpatient", "Maternity", "Paediatrics", "Surgical"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Firestore
        db = FirebaseFirestore.getInstance();
        patientsRef = db.collection("patients");

        initViews();
        setupSpinners();
        setupRecyclerView();
        setupListeners();

        // Start listening to real-time updates
        listenToPatients();
    }

    private void initViews() {
        etPatientId = findViewById(R.id.etPatientId);
        etFullName = findViewById(R.id.etFullName);
        etAge = findViewById(R.id.etAge);
        etPhone = findViewById(R.id.etPhone);
        rgGender = findViewById(R.id.rgGender);
        rbFemale = findViewById(R.id.rbFemale);
        rbMale = findViewById(R.id.rbMale);
        spWard = findViewById(R.id.spWard);
        spFilterWard = findViewById(R.id.spFilterWard);
        swAdmitted = findViewById(R.id.swAdmitted);
        swFilterAdmitted = findViewById(R.id.swFilterAdmitted);
        btnSearch = findViewById(R.id.btnSearch);
        btnRegister = findViewById(R.id.btnRegister);
        btnUpdate = findViewById(R.id.btnUpdate);
        btnDelete = findViewById(R.id.btnDelete);
        btnClear = findViewById(R.id.btnClear);
        rvPatients = findViewById(R.id.rvPatients);
    }

    private void setupSpinners() {
        ArrayAdapter<String> wardAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, wards);
        spWard.setAdapter(wardAdapter);

        ArrayAdapter<String> filterAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, filterWards);
        spFilterWard.setAdapter(filterAdapter);
    }

    private void setupRecyclerView() {
        patientList = new ArrayList<>();
        adapter = new PatientAdapter(patientList, this::populateForm);
        rvPatients.setLayoutManager(new LinearLayoutManager(this));
        rvPatients.setAdapter(adapter);
    }

    private void setupListeners() {
        btnRegister.setOnClickListener(v -> registerPatient());
        btnSearch.setOnClickListener(v -> searchPatient());
        btnUpdate.setOnClickListener(v -> updatePatient());
        btnDelete.setOnClickListener(v -> confirmDeletePatient());
        btnClear.setOnClickListener(v -> clearForm());

        // Filter listeners (Extension task)
        spFilterWard.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                listenToPatients();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        swFilterAdmitted.setOnCheckedChangeListener((buttonView, isChecked) -> listenToPatients());
    }

    // 1. CREATE: Validate and register without overwriting
    private void registerPatient() {
        String id = etPatientId.getText().toString().trim().toUpperCase();
        String name = etFullName.getText().toString().trim();
        String ageStr = etAge.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String ward = spWard.getSelectedItem().toString();
        boolean admitted = swAdmitted.isChecked();

        // Validation
        if (!id.matches("^P\\d{4}$")) {
            etPatientId.setError("Format must be P followed by 4 digits (e.g., P0001)");
            etPatientId.requestFocus();
            return;
        }
        if (name.length() < 3) {
            etFullName.setError("Full name must be at least 3 characters");
            etFullName.requestFocus();
            return;
        }
        int selectedGenderId = rgGender.getCheckedRadioButtonId();
        if (selectedGenderId == -1) {
            Toast.makeText(this, "Please select a gender", Toast.LENGTH_SHORT).show();
            return;
        }
        String gender = (selectedGenderId == R.id.rbFemale) ? "Female" : "Male";

        int age;
        try {
            age = Integer.parseInt(ageStr);
            if (age < 0 || age > 120) {
                etAge.setError("Age must be between 0 and 120");
                etAge.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            etAge.setError("Enter a valid numeric age");
            etAge.requestFocus();
            return;
        }

        if (!phone.matches("^(07|01)\\d{8}$")) {
            etPhone.setError("Phone must be 10 digits starting with 07 or 01");
            etPhone.requestFocus();
            return;
        }

        // Check if document exists before writing
        patientsRef.document(id).get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                etPatientId.setError("Patient ID already exists!");
                Toast.makeText(this, "Error: Patient ID " + id + " is already registered.", Toast.LENGTH_SHORT).show();
            } else {
                Patient patient = new Patient(id, name, gender, age, phone, ward, admitted);
                patientsRef.document(id).set(patient)
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(this, "Patient registered successfully", Toast.LENGTH_SHORT).show();
                            clearForm();
                        })
                        .addOnFailureListener(e -> Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });
    }

    // 2. READ: Search by ID and fill form
    private void searchPatient() {
        String id = etPatientId.getText().toString().trim().toUpperCase();
        if (!id.matches("^P\\d{4}$")) {
            etPatientId.setError("Enter valid ID (e.g., P0001) to search");
            return;
        }

        patientsRef.document(id).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Patient patient = documentSnapshot.toObject(Patient.class);
                        if (patient != null) {
                            populateForm(patient);
                            Toast.makeText(this, "Patient loaded", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(this, "Patient not found", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Search error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    // Real-time listener with Extension filters
    private void listenToPatients() {
        if (firestoreListener != null) {
            firestoreListener.remove();
        }

        Query query = patientsRef;
        String selectedFilterWard = spFilterWard.getSelectedItem().toString();
        boolean onlyAdmitted = swFilterAdmitted.isChecked();

        if (!selectedFilterWard.equals("All Wards")) {
            query = query.whereEqualTo("ward", selectedFilterWard);
        }
        if (onlyAdmitted) {
            query = query.whereEqualTo("admitted", true);
        }

        firestoreListener = query.addSnapshotListener((snapshots, error) -> {
            if (error != null) {
                Toast.makeText(this, "Listen failed: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                return;
            }
            if (snapshots != null) {
                patientList.clear();
                for (DocumentSnapshot doc : snapshots.getDocuments()) {
                    Patient p = doc.toObject(Patient.class);
                    if (p != null) {
                        patientList.add(p);
                    }
                }
                adapter.notifyDataSetChanged();
            }
        });
    }

    // 3. UPDATE: Phone, ward, or admission status
    private void updatePatient() {
        String id = etPatientId.getText().toString().trim().toUpperCase();
        String phone = etPhone.getText().toString().trim();
        String ward = spWard.getSelectedItem().toString();
        boolean admitted = swAdmitted.isChecked();

        if (!id.matches("^P\\d{4}$")) {
            etPatientId.setError("Enter valid Patient ID to update");
            return;
        }
        if (!phone.matches("^(07|01)\\d{8}$")) {
            etPhone.setError("Phone must be 10 digits starting with 07 or 01");
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("phone", phone);
        updates.put("ward", ward);
        updates.put("admitted", admitted);

        patientsRef.document(id).update(updates)
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Patient updated", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Update failed (check if ID exists): " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    // 4. DELETE: With confirmation dialog
    private void confirmDeletePatient() {
        String id = etPatientId.getText().toString().trim().toUpperCase();
        if (!id.matches("^P\\d{4}$")) {
            etPatientId.setError("Enter valid Patient ID to delete");
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Delete Patient")
                .setMessage("Are you sure you want to permanently remove patient " + id + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    patientsRef.document(id).delete()
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "Patient deleted", Toast.LENGTH_SHORT).show();
                                clearForm();
                            })
                            .addOnFailureListener(e -> Toast.makeText(this, "Delete failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void populateForm(Patient patient) {
        etPatientId.setText(patient.getPatientId());
        etFullName.setText(patient.getFullName());
        etAge.setText(String.valueOf(patient.getAge()));
        etPhone.setText(patient.getPhone());
        swAdmitted.setChecked(patient.isAdmitted());

        if ("Female".equalsIgnoreCase(patient.getGender())) {
            rbFemale.setChecked(true);
        } else {
            rbMale.setChecked(true);
        }

        for (int i = 0; i < wards.length; i++) {
            if (wards[i].equalsIgnoreCase(patient.getWard())) {
                spWard.setSelection(i);
                break;
            }
        }
    }

    private void clearForm() {
        etPatientId.setText("");
        etFullName.setText("");
        etAge.setText("");
        etPhone.setText("");
        rgGender.clearCheck();
        spWard.setSelection(0);
        swAdmitted.setChecked(false);
        etPatientId.setError(null);
        etFullName.setError(null);
        etAge.setError(null);
        etPhone.setError(null);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (firestoreListener != null) {
            firestoreListener.remove();
        }
    }
}