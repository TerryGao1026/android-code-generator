package com.terrygao.codegen.state;

import com.terrygao.codegen.model.LoadedTemplate;
import com.terrygao.codegen.model.MethodMeta;
import com.terrygao.codegen.template.DynamicTemplateManager;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 只记忆公有方法选择（字段不再选择）。
 */
public class TemplateStateStore {

    public static class TemplateSelectionState {
        public String packageName;
        public String className;
        public Set<String> selectedMethods = new LinkedHashSet<>(); // 仅公有方法
    }

    private final Map<String, TemplateSelectionState> stateMap = new ConcurrentHashMap<>();
    private final DynamicTemplateManager manager;

    public TemplateStateStore(DynamicTemplateManager manager) {
        this.manager = manager;
    }

    public TemplateSelectionState getOrCreate(String templateId) {
        return stateMap.computeIfAbsent(templateId, this::createDefaultState);
    }

    private TemplateSelectionState createDefaultState(String templateId) {
        LoadedTemplate lt = manager.get(templateId);
        TemplateSelectionState s = new TemplateSelectionState();
        if (lt != null) {
            s.packageName = lt.getOriginalPackage();
            s.className = lt.getOriginalClassName();
            for (MethodMeta m : lt.getMethods()) {
                if (m.isPublic() && (m.isRequired() || m.isDefaultSelected())) {
                    s.selectedMethods.add(m.getName());
                }
            }
        }
        return s;
    }

    public void save(String templateId, TemplateSelectionState state) {
        stateMap.put(templateId, state);
    }

    public void clear() { stateMap.clear(); }

    public Map<String, TemplateSelectionState> snapshot() {
        return Collections.unmodifiableMap(stateMap);
    }
}