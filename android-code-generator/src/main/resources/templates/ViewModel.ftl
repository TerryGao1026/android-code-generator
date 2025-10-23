package ${packageName};

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

/**
 * 自动生成的 ViewModel
 */
public class ${className} extends ViewModel {

    <#if enableLiveData>
    private final MutableLiveData<String> text = new MutableLiveData<>();

    public ${className}() {
        text.setValue("初始数据");
    }

    public LiveData<String> getText() {
        return text;
    }
    </#if>

    // TODO 添加更多业务逻辑
}