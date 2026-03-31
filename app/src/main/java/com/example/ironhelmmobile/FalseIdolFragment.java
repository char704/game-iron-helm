package com.example.ironhelmmobile;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * FalseIdolFragment - Màn hình Thần Tượng Giả (False Idol)
 * Hiển thị đè toàn màn hình lên GameMainFragment
 */
public class FalseIdolFragment extends Fragment {

    private static final String TAG = "FALSE_IDOL";

    private Button btnComplete;

    public FalseIdolFragment() {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_false_idol, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "FalseIdolFragment đã được khởi tạo");

        btnComplete = view.findViewById(R.id.btnComplete);

        btnComplete.setOnClickListener(v -> {
            getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());
            getParentFragmentManager().popBackStack();
        });
    }
}

