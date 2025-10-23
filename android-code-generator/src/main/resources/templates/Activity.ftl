package ${packageName};

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
<#if viewBinding>
import ${packageName}.databinding.${className}Binding;
</#if>

/**
 * 自动生成的 Activity
 */
public class ${className} extends AppCompatActivity {

    <#if viewBinding>
    private ${className}Binding binding;
    </#if>

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        <#if viewBinding>
        binding = ${className}Binding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        <#else>
        setContentView(R.layout.${layoutName});
        </#if>
        initViews();
    }

    private void initViews() {
        // TODO 初始化视图
        <#if clickListener>
        // 示例点击事件
        // binding.someButton.setOnClickListener(v -> {
        //     // TODO handle click
        // });
        </#if>
    }
}