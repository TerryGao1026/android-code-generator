package ${packageName};

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
<#if viewBinding>
import ${packageName}.databinding.${className}ItemBinding;
</#if>
import java.util.ArrayList;
import java.util.List;

/**
 * 自动生成的 RecyclerView Adapter
 */
public class ${className} extends RecyclerView.Adapter<${className}.ViewHolder> {

    private final List<${dataType}> items = new ArrayList<>();

    public void setData(List<${dataType}> data) {
        items.clear();
        if (data != null) {
            items.addAll(data);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        <#if viewBinding>
        ${className}ItemBinding binding = ${className}ItemBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
        <#else>
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.${listItemLayout}, parent, false);
        return new ViewHolder(view);
        </#if>
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ${dataType} item = items.get(position);
        // TODO 绑定数据
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        <#if viewBinding>
        ${className}ItemBinding binding;
        ViewHolder(${className}ItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
        <#else>
        ViewHolder(View itemView) {
            super(itemView);
            // TODO findViewById
        }
        </#if>
    }
}