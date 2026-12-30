package com.mowtiie.keyheimer.ui.activities;

import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;

import com.mowtiie.keyheimer.data.Check;
import com.mowtiie.keyheimer.data.Secret;
import com.mowtiie.keyheimer.data.SecretDao;
import com.mowtiie.keyheimer.databinding.ActivityHistoryBinding;
import com.mowtiie.keyheimer.ui.Views;
import com.mowtiie.keyheimer.ui.adapters.CheckAdapter;
import com.mowtiie.keyheimer.util.AppExecutors;

import java.util.Collections;
import java.util.List;

public class HistoryActivity extends KeyheimerActivity {

    public static final String EXTRA_SECRET_ID = "secret_id";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivityHistoryBinding binding = ActivityHistoryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        Views.applySystemBarInsets(binding.historyRoot, binding.appBarLayout, binding.recyclerChecks);

        String secretId = getIntent().getStringExtra(EXTRA_SECRET_ID);
        SecretDao dao = new SecretDao(this);
        AppExecutors.getInstance().diskIO().execute(() -> {
            Secret secret = dao.getById(secretId);
            List<Check> history = dao.getHistory(secretId);
            Collections.reverse(history);
            AppExecutors.getInstance().mainThread(() -> {
                if (secret == null) {
                    finish();
                    return;
                }
                binding.toolbar.setSubtitle(secret.getName());
                binding.recyclerChecks.setAdapter(new CheckAdapter(history));
                binding.textHistoryEmpty.setVisibility(history.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }
}
