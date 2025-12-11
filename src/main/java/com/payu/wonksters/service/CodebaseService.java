package com.payu.wonksters.service;

import com.payu.wonksters.config.ServiceConfig;
import com.payu.wonksters.config.ServiceConfig.ServiceDefinition;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@Slf4j
@RequiredArgsConstructor
public class CodebaseService {
    
    private final ServiceConfig serviceConfig;
    
    public String getCodebaseInfo(String serviceId) {
        ServiceDefinition service = serviceConfig.getServices().get(serviceId);
        if (service == null) {
            return "Service '" + serviceId + "' not found";
        }
        
        Path basePath = Path.of(service.getCodebasePath());
        if (!Files.exists(basePath)) {
            return "Codebase path not accessible: " + service.getCodebasePath();
        }
        
        StringBuilder info = new StringBuilder();
        info.append("# Codebase Info: ").append(serviceId).append("\n\n");
        info.append("**Path:** ").append(service.getCodebasePath()).append("\n");
        info.append("**Build Tool:** ").append(service.getBuildTool()).append("\n");
        info.append("**Main Class:** ").append(getMainClass(serviceId)).append("\n");
        info.append("**Has Dockerfile:** ").append(Files.exists(basePath.resolve("Dockerfile")) ? "Yes" : "No").append("\n\n");
        
        // Spring Profiles
        List<String> profiles = getSpringProfiles(basePath);
        if (!profiles.isEmpty()) {
            info.append("## Spring Profiles\n");
            profiles.forEach(p -> info.append("- ").append(p).append("\n"));
            info.append("\n");
        }
        
        // Recent commits
        info.append("## Recent Commits\n");
        getRecentCommits(basePath).forEach(c -> info.append("- ").append(c).append("\n"));
        
        return info.toString();
    }
    
    public String readConfig(String serviceId, String profile) {
        ServiceDefinition service = serviceConfig.getServices().get(serviceId);
        if (service == null) {
            return "Service '" + serviceId + "' not found";
        }
        
        String configFile = profile != null && !profile.isEmpty() 
                ? "application-" + profile + ".properties" 
                : "application.properties";
        
        Path configPath = Path.of(service.getCodebasePath(), "src/main/resources", configFile);
        
        if (!Files.exists(configPath)) {
            return "Config file not found: " + configPath;
        }
        
        try {
            return Files.readString(configPath);
        } catch (IOException e) {
            return "Error reading config: " + e.getMessage();
        }
    }
    
    public String getStructure(String serviceId) {
        ServiceDefinition service = serviceConfig.getServices().get(serviceId);
        if (service == null) {
            return "Service '" + serviceId + "' not found";
        }
        
        Path basePath = Path.of(service.getCodebasePath());
        if (!Files.exists(basePath)) {
            return "Codebase path not accessible";
        }
        
        StringBuilder structure = new StringBuilder();
        structure.append(basePath.getFileName()).append("/\n");
        
        try {
            buildTree(basePath, structure, "", 0, 3);
        } catch (IOException e) {
            return "Error reading directory structure: " + e.getMessage();
        }
        
        return structure.toString();
    }
    
    public String checkBuildStatus(String serviceId) {
        ServiceDefinition service = serviceConfig.getServices().get(serviceId);
        if (service == null) {
            return "Service '" + serviceId + "' not found";
        }
        
        Path basePath = Path.of(service.getCodebasePath());
        Path buildDir = service.getBuildTool() == ServiceConfig.BuildTool.gradle 
                ? basePath.resolve("build/libs") 
                : basePath.resolve("target");
        
        if (!Files.exists(buildDir)) {
            String cmd = service.getBuildTool() == ServiceConfig.BuildTool.gradle 
                    ? "./gradlew build" : "mvn package";
            return "⚠️ **No Build**\n\nNo build artifacts found. Run: " + cmd;
        }
        
        try (Stream<Path> files = Files.list(buildDir)) {
            List<String> artifacts = files
                    .filter(f -> f.toString().endsWith(".jar") || f.toString().endsWith(".war"))
                    .map(f -> f.getFileName().toString())
                    .collect(Collectors.toList());
            
            if (artifacts.isEmpty()) {
                return "⚠️ **No Build**\n\nNo JAR/WAR files found";
            }
            
            return "✅ **Build Found**\n\nArtifacts: " + String.join(", ", artifacts);
        } catch (IOException e) {
            return "Error checking build: " + e.getMessage();
        }
    }
    
    public List<String> searchInService(String serviceId, String term) {
        ServiceDefinition service = serviceConfig.getServices().get(serviceId);
        if (service == null) {
            return List.of("Service '" + serviceId + "' not found");
        }
        
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "grep", "-r", "--include=*.java", "--include=*.properties", 
                    "--include=*.xml", "-l", term, "src/"
            );
            pb.directory(new File(service.getCodebasePath()));
            pb.redirectErrorStream(true);
            
            Process process = pb.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            
            List<String> results = reader.lines().limit(20).collect(Collectors.toList());
            process.waitFor();
            
            return results.isEmpty() ? List.of("No matches found") : results;
        } catch (Exception e) {
            return List.of("Error searching: " + e.getMessage());
        }
    }
    
    public List<String> getControllers(String serviceId) {
        ServiceDefinition service = serviceConfig.getServices().get(serviceId);
        if (service == null) {
            return List.of();
        }
        
        Path srcPath = Path.of(service.getCodebasePath(), "src/main/java");
        if (!Files.exists(srcPath)) {
            return List.of();
        }
        
        try (Stream<Path> files = Files.walk(srcPath)) {
            return files
                    .filter(p -> p.toString().endsWith("Controller.java"))
                    .map(p -> srcPath.relativize(p).toString())
                    .collect(Collectors.toList());
        } catch (IOException e) {
            return List.of();
        }
    }
    
    public String getEndpoints(String serviceId) {
        ServiceDefinition service = serviceConfig.getServices().get(serviceId);
        if (service == null) {
            return "Service '" + serviceId + "' not found";
        }
        
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "grep", "-rh", 
                    "@RequestMapping\\|@GetMapping\\|@PostMapping\\|@PutMapping\\|@DeleteMapping",
                    "--include=*.java", "src/main/java"
            );
            pb.directory(new File(service.getCodebasePath()));
            pb.redirectErrorStream(true);
            
            Process process = pb.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            
            String result = reader.lines().limit(30).collect(Collectors.joining("\n"));
            process.waitFor();
            
            return result.isEmpty() ? "No endpoints found" : result;
        } catch (Exception e) {
            return "Error searching for endpoints: " + e.getMessage();
        }
    }
    
    public String getDependencies(String serviceId) {
        ServiceDefinition service = serviceConfig.getServices().get(serviceId);
        if (service == null) {
            return "Service '" + serviceId + "' not found";
        }
        
        Path basePath = Path.of(service.getCodebasePath());
        
        if (service.getBuildTool() == ServiceConfig.BuildTool.gradle) {
            Path buildGradle = basePath.resolve("build.gradle");
            if (Files.exists(buildGradle)) {
                try {
                    String content = Files.readString(buildGradle);
                    return extractGradleDependencies(content);
                } catch (IOException e) {
                    return "Error reading build.gradle";
                }
            }
        } else {
            Path pomXml = basePath.resolve("pom.xml");
            if (Files.exists(pomXml)) {
                try {
                    String content = Files.readString(pomXml);
                    return extractMavenDependencies(content);
                } catch (IOException e) {
                    return "Error reading pom.xml";
                }
            }
        }
        
        return "Build file not found";
    }
    
    public String getBuildCommand(String serviceId) {
        ServiceDefinition service = serviceConfig.getServices().get(serviceId);
        if (service == null) {
            return "Service '" + serviceId + "' not found";
        }
        
        String cmd = service.getBuildTool() == ServiceConfig.BuildTool.gradle 
                ? "./gradlew clean build -x test" 
                : "mvn clean package -DskipTests";
        
        return "cd " + service.getCodebasePath() + " && " + cmd;
    }
    
    public String getTestCommand(String serviceId) {
        ServiceDefinition service = serviceConfig.getServices().get(serviceId);
        if (service == null) {
            return "Service '" + serviceId + "' not found";
        }
        
        String cmd = service.getBuildTool() == ServiceConfig.BuildTool.gradle 
                ? "./gradlew test" 
                : "mvn test";
        
        return "cd " + service.getCodebasePath() + " && " + cmd;
    }
    
    private String getMainClass(String serviceId) {
        Map<String, String> mainClasses = Map.of(
                "storecard", "com.payu.storecard.StorecardApplication",
                "re", "com.payu.recommendationengine.RecommendationEngineApplication",
                "apilayer", "com.payu.apilayer.ApiLayerApplication",
                "otp-service", "com.payu.otp.OtpAuthenticationApplication"
        );
        return mainClasses.getOrDefault(serviceId, "Unknown");
    }
    
    private List<String> getSpringProfiles(Path basePath) {
        Path resourcesPath = basePath.resolve("src/main/resources");
        if (!Files.exists(resourcesPath)) {
            return List.of();
        }
        
        try (Stream<Path> files = Files.list(resourcesPath)) {
            return files
                    .map(p -> p.getFileName().toString())
                    .filter(name -> name.matches("application-\\w+\\.properties"))
                    .map(name -> name.replace("application-", "").replace(".properties", ""))
                    .collect(Collectors.toList());
        } catch (IOException e) {
            return List.of();
        }
    }
    
    private List<String> getRecentCommits(Path basePath) {
        try {
            ProcessBuilder pb = new ProcessBuilder("git", "log", "--oneline", "-5");
            pb.directory(basePath.toFile());
            pb.redirectErrorStream(true);
            
            Process process = pb.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            
            List<String> commits = reader.lines().collect(Collectors.toList());
            process.waitFor();
            
            return commits.isEmpty() ? List.of("No git history") : commits;
        } catch (Exception e) {
            return List.of("Unable to fetch git history");
        }
    }
    
    private void buildTree(Path dir, StringBuilder sb, String prefix, int depth, int maxDepth) throws IOException {
        if (depth > maxDepth) return;
        
        List<Path> items;
        try (Stream<Path> stream = Files.list(dir)) {
            items = stream
                    .filter(p -> !p.getFileName().toString().startsWith("."))
                    .filter(p -> !Set.of("node_modules", "target", "build", "out", ".gradle", ".idea")
                            .contains(p.getFileName().toString()))
                    .sorted()
                    .collect(Collectors.toList());
        }
        
        for (int i = 0; i < items.size() && sb.length() < 5000; i++) {
            Path item = items.get(i);
            boolean isLast = i == items.size() - 1;
            String connector = isLast ? "└── " : "├── ";
            String childPrefix = prefix + (isLast ? "    " : "│   ");
            
            if (Files.isDirectory(item)) {
                sb.append(prefix).append(connector).append(item.getFileName()).append("/\n");
                buildTree(item, sb, childPrefix, depth + 1, maxDepth);
            } else if (depth < 2 || item.toString().endsWith(".java") || 
                       item.toString().endsWith(".properties") || item.toString().endsWith(".xml")) {
                sb.append(prefix).append(connector).append(item.getFileName()).append("\n");
            }
        }
    }
    
    private String extractGradleDependencies(String content) {
        List<String> deps = new ArrayList<>();
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("implementation\\s*['\"](.+?)['\"]");
        java.util.regex.Matcher matcher = pattern.matcher(content);
        
        while (matcher.find() && deps.size() < 30) {
            deps.add("implementation '" + matcher.group(1) + "'");
        }
        
        return deps.isEmpty() ? "No dependencies found" : String.join("\n", deps);
    }
    
    private String extractMavenDependencies(String content) {
        List<String> deps = new ArrayList<>();
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("<artifactId>(.+?)</artifactId>");
        java.util.regex.Matcher matcher = pattern.matcher(content);
        
        while (matcher.find() && deps.size() < 30) {
            deps.add("<artifactId>" + matcher.group(1) + "</artifactId>");
        }
        
        return deps.isEmpty() ? "No dependencies found" : String.join("\n", deps);
    }
}

