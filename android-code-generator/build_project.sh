#!/usr/bin/env bash
set -e

echo "==> 创建目录结构..."
mkdir -p android-code-generator/src/main/java/com/terrygao/codegen/ui
mkdir -p android-code-generator/src/main/java/com/terrygao/codegen/template
mkdir -p android-code-generator/src/main/java/com/terrygao/codegen/generator
mkdir -p android-code-generator/src/main/java/com/terrygao/codegen/model
mkdir -p android-code-generator/src/main/java/com/terrygao/codegen/util
mkdir -p android-code-generator/src/main/resources/fxml
mkdir -p android-code-generator/src/main/resources/templates

write() {
  local file=$1
  shift
  cat > "$file" <<'EOF'
$CONTENT$
EOF
}

# 你可以把上面各文件内容粘贴替换到对应文件，这里为了简化请手动复制。
echo "目录创建完成，请将上面展示的文件内容复制到对应路径。"
echo "完成后进入 android-code-generator 目录执行: git init && git add . && git commit -m 'feat: init'"
