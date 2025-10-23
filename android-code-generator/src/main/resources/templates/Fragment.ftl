package ${packageName};

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
<#if viewBinding>
import ${packageName}.databinding.${className}Binding;
</#if>

/**
 * 自动生成的 Fragment
 */
public class ${className} extends Fragment {

    <#if viewBinding>
    private ${className}Binding binding;
    </#if>

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        <#if viewBinding>
        binding = ${className}Binding.inflate(inflater, container, false);
        return binding.getRoot();
        <#else>
        return inflater.inflate(R.layout.${layoutName}, container, false);
        </#if>
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews();
    }

    private void initViews() {
        // TODO 初始化
        <#if clickListener>
        // 例：binding.button.setOnClickListener(v -> {});
        </#if>
    }

    <#if viewBinding>
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
    </#if>
}