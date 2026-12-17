package com.grandy.framework.generator;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import org.apache.velocity.Template;
import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.Velocity;

import java.io.File;
import java.io.FileWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.*;

public class Generator {
    private static String dbUrl;
    private static String dbUsername;
    private static String dbPassword;

    public static void main(String[] args) {
        initDbConfig();
        String tablePrefix = "";
        boolean backendOnly = false;
        List<String> tables = new ArrayList<>();
        if (args != null && args.length > 0) {
            for (String arg : args) {
                if ("--backend-only".equals(arg)) {
                    backendOnly = true;
                } else if (arg.startsWith("--prefix=")) {
                    tablePrefix = arg.substring("--prefix=".length());
                } else if (StrUtil.isNotBlank(arg)) {
                    tables.add(arg);
                }
            }
        }
        if (tables.isEmpty()) {
            tables.add("mes_material");
        }
        try {
            // 1. Initialize Velocity
            initVelocity();

            try (Connection conn = DriverManager.getConnection(dbUrl, dbUsername, dbPassword)) {
                for (String tableName : tables) {
                    generateTable(conn, tableName, tablePrefix, backendOnly);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void initDbConfig() {
        dbUrl = System.getenv("GENERATOR_DB_URL");
        dbUsername = System.getenv("GENERATOR_DB_USERNAME");
        dbPassword = System.getenv("GENERATOR_DB_PASSWORD");
        if (StrUtil.isNotBlank(dbUrl) && StrUtil.isNotBlank(dbUsername)) {
            return;
        }
        Path devYml = Path.of(System.getProperty("user.dir"), "grandy-web/src/main/resources/application-dev.yml");
        if (!Files.exists(devYml)) {
            devYml = Path.of("grandy-web/src/main/resources/application-dev.yml");
        }
        if (Files.exists(devYml)) {
            try {
                List<String> lines = Files.readAllLines(devYml);
                for (String line : lines) {
                    String trimmed = line.trim();
                    if (StrUtil.isBlank(dbUrl) && trimmed.startsWith("url:") && trimmed.contains("jdbc:mysql:")) {
                        dbUrl = trimmed.substring("url:".length()).trim();
                    } else if (StrUtil.isBlank(dbUsername) && trimmed.startsWith("username:")) {
                        dbUsername = trimmed.substring("username:".length()).trim();
                    } else if (StrUtil.isBlank(dbPassword) && trimmed.startsWith("password:") && StrUtil.isNotBlank(dbUsername)) {
                        dbPassword = trimmed.substring("password:".length()).trim();
                        break;
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to read application-dev.yml for Generator DB config", e);
            }
        }
        if (StrUtil.isBlank(dbUrl) || StrUtil.isBlank(dbUsername)) {
            throw new IllegalStateException("Please configure GENERATOR_DB_URL / GENERATOR_DB_USERNAME / GENERATOR_DB_PASSWORD or local application-dev.yml");
        }
    }

    private static void generateTable(Connection conn, String tableName, String tablePrefix, boolean backendOnly) throws Exception {
        // 2. Fetch Metadata from DB
        Map<String, Object> tableInfo = getTableInfo(conn, tableName, tablePrefix);
        List<Map<String, Object>> columns = getColumns(conn, tableName);
        if (columns.isEmpty()) {
            System.out.println("No columns found for table: " + tableName);
            return;
        }
        tableInfo.put("columns", columns);

        String moduleName = "grandy-web";
        String packageName = "com.grandy.web";

        tableInfo.put("packageName", packageName);
        tableInfo.put("moduleName", moduleName);
        tableInfo.put("businessName", tableName);
        tableInfo.put("functionName", tableInfo.get("tableComment"));
        tableInfo.put("author", "grandy");
        tableInfo.put("datetime", DateUtil.now());

        // 3. Prepare Context
        VelocityContext context = prepareContext(tableInfo);

        // 4. Render Templates
        List<String> templates = new ArrayList<>();
        templates.add("vm/java/domain.java.vm");
        templates.add("vm/java/service.java.vm");
        templates.add("vm/java/controller.java.vm");
        templates.add("vm/dto/domain.dto.vm");
        if (!backendOnly) {
            templates.add("vm/vue/api.ts.vm");
            templates.add("vm/vue/index.vue.vm");
        }

        for (String template : templates) {
            StringWriter sw = new StringWriter();
            Template tpl = Velocity.getTemplate(template, "UTF-8");
            tpl.merge(context, sw);

            // 5. Write to File
            String fileName = getFileName(template, tableInfo, moduleName);
            if (fileName != null) {
                File file = new File(fileName);
                if (file.exists()) {
                    System.out.println("File already exists, skip: " + fileName);
                    continue;
                }
                if (!file.getParentFile().exists()) {
                    file.getParentFile().mkdirs();
                }
                try (FileWriter fw = new FileWriter(file)) {
                    fw.write(sw.toString());
                }
                System.out.println("Generated: " + fileName);
            }
        }
    }

    private static void initVelocity() {
        Properties p = new Properties();
        try {
            p.setProperty("resource.loader.file.class", "org.apache.velocity.runtime.resource.loader.ClasspathResourceLoader");
            p.setProperty(Velocity.INPUT_ENCODING, "UTF-8");
            Velocity.init(p);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Get output file name
     */
    public static String getFileName(String template, Map<String, Object> tableInfo, String moduleName) {
        String packageName = (String) tableInfo.get("packageName");
        String className = (String) tableInfo.get("ClassName");
        String packagePath = packageName.replace(".", "/");

        // Project root path (assuming running from project root)
        String projectPath = System.getProperty("user.dir");

        // Construct base path: projectPath/moduleName/src/main
        String javaPath = projectPath + "/" + moduleName + "/src/main/java/" + packagePath;
        String dtoPath = projectPath + "/" + moduleName + "/src/main/dto";

        if (template.contains("domain.java.vm")) {
            return javaPath + "/domain/" + className + ".java";
        }
        if (template.contains("service.java.vm")) {
            return javaPath + "/service/" + className + "Service.java";
        }
        if (template.contains("controller.java.vm")) {
            return javaPath + "/controller/" + className + "Controller.java";
        }
        if (template.contains("domain.dto.vm")) {
            return dtoPath + "/" + className + ".dto";
        }

        String frontendModuleName = "grandy-ui";
        String apiPath = projectPath + "/" + frontendModuleName + "/src/api";
        String viewPath = projectPath + "/" + frontendModuleName + "/src/views";

        if (template.contains("api.ts.vm")) {
            return apiPath + "/" + tableInfo.get("className") + ".ts";
        }
        if (template.contains("index.vue.vm")) {
            return viewPath + "/" + tableInfo.get("className") + "/index.vue";
        }

        return null;
    }

    private static Map<String, Object> getTableInfo(Connection conn, String tableName, String tablePrefix) throws Exception {
        Map<String, Object> tableInfo = new HashMap<>();
        // Table prefix to remove

        try (PreparedStatement ps = conn.prepareStatement("SELECT table_name, table_comment FROM information_schema.tables WHERE table_schema = (SELECT DATABASE()) AND table_name = ?")) {
            ps.setString(1, tableName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    tableInfo.put("tableName", rs.getString("table_name"));
                    tableInfo.put("tableComment", rs.getString("table_comment"));

                    String classNameStr = tableName;
                    if (StrUtil.isNotEmpty(tablePrefix) && tableName.startsWith(tablePrefix)) {
                        classNameStr = tableName.substring(tablePrefix.length());
                    }

                    String className = StrUtil.upperFirst(StrUtil.toCamelCase(classNameStr));
                    tableInfo.put("ClassName", className);
                    tableInfo.put("className", StrUtil.lowerFirst(className));
                }
            }
        }
        return tableInfo;
    }

    private static List<Map<String, Object>> getColumns(Connection conn, String tableName) throws Exception {
        List<Map<String, Object>> columns = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT column_name, data_type, column_comment, column_key, extra, is_nullable FROM information_schema.columns WHERE table_schema = (SELECT DATABASE()) AND table_name = ? ORDER BY ordinal_position")) {
            ps.setString(1, tableName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String columnName = rs.getString("column_name");
                    String javaField = StrUtil.toCamelCase(columnName);
                    if (isSuperColumn(javaField)){
                        continue;
                    }
                    Map<String, Object> column = new HashMap<>();
                    column.put("javaField", javaField);
                    String dataType = rs.getString("data_type");
                    String columnComment = rs.getString("column_comment");
                    String columnKey = rs.getString("column_key");
                    String extra = rs.getString("extra");
                    String isNullable = rs.getString("is_nullable");

                    column.put("columnName", columnName);
                    column.put("columnComment", columnComment);
                    column.put("capJavaField", StrUtil.upperFirst(javaField));

                    String javaType = mapToJavaType(dataType);
                    column.put("javaType", javaType);

                    boolean isPk = "PRI".equals(columnKey);
                    column.put("pk", isPk);
                    column.put("increment", "auto_increment".equals(extra));
                    column.put("required", "NO".equals(isNullable));

                    // Default flags for simplicity
                    column.put("query", true);
                    column.put("list", true);
                    column.put("edit", true);
                    column.put("insert", true);

                    columns.add(column);
                }
            }
        }
        return columns;
    }

    private static String mapToJavaType(String dataType) {
        if ("bigint".equals(dataType)) return "Long";
        if ("int".equals(dataType) || "tinyint".equals(dataType) || "smallint".equals(dataType)) return "Integer";
        if ("varchar".equals(dataType) || "char".equals(dataType) || "text".equals(dataType) || "longtext".equals(dataType))
            return "String";
        if ("datetime".equals(dataType) || "timestamp".equals(dataType)) return "LocalDateTime";
        if ("date".equals(dataType) ) return "LocalDate";
        if ("decimal".equals(dataType)) return "BigDecimal";
        return "String";
    }

    private static VelocityContext prepareContext(Map<String, Object> tableInfo) {
        VelocityContext context = new VelocityContext();
        context.put("tableName", tableInfo.get("tableName"));
        context.put("tableComment", tableInfo.get("tableComment"));
        context.put("ClassName", tableInfo.get("ClassName"));
        context.put("className", tableInfo.get("className"));
        context.put("packageName", tableInfo.get("packageName"));
        context.put("moduleName", tableInfo.get("moduleName"));
        context.put("businessName", tableInfo.get("businessName"));
        context.put("functionName", tableInfo.get("functionName"));
        context.put("author", tableInfo.get("author"));
        context.put("datetime", tableInfo.get("datetime"));
        context.put("columns", tableInfo.get("columns"));

        // Find PK column
        List<Map<String, Object>> columns = (List<Map<String, Object>>) tableInfo.get("columns");
        for (Map<String, Object> col : columns) {
            if ((Boolean) col.get("pk")) {
                context.put("pkColumn", col);
                break;
            }
        }

        // Import list
        List<String> importList = new ArrayList<>();
        for (Map<String, Object> col : columns) {
            String javaType = (String) col.get("javaType");
            if ("LocalDateTime".equals(javaType) && !importList.contains("java.util.LocalDateTime")) {
                importList.add("java.time.LocalDateTime");
                importList.add("com.fasterxml.jackson.annotation.JsonFormat");
            } else if ("BigDecimal".equals(javaType) && !importList.contains("java.math.BigDecimal")) {
                importList.add("java.math.BigDecimal");
            }
        }
        context.put("importList", importList);
        context.put("permissionPrefix", tableInfo.get("moduleName") + ":" + tableInfo.get("businessName"));
        context.put("table", tableInfo); // For templates accessing $table properties like $table.tree (defaulting to null/false)

        return context;
    }

    public static boolean isSuperColumn(String javaField) {
        return "createBy".equals(javaField) || "createTime".equals(javaField) || "updateBy".equals(javaField) || "updateTime".equals(javaField) || "remark".equals(javaField);
    }
}
