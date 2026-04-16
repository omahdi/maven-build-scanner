package com.intuit.maven.extensions.build.scanner.infra;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.intuit.maven.extensions.build.scanner.model.Project;
import com.intuit.maven.extensions.build.scanner.model.ProjectSummary;
import com.intuit.maven.extensions.build.scanner.model.SessionProfile;
import com.intuit.maven.extensions.build.scanner.model.SessionSummary;
import java.io.File;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import lombok.SneakyThrows;

public class DiskDataStorage {
  private static final String RESULTS =
      System.getProperty("user.home") + File.separator + ".mvn" + File.separator + "scans";
  private static final String SESSION_SUMMARIES = RESULTS + File.separator + "session-summaries";
  private static final String PROJECT_SUMMARIES = RESULTS + File.separator + "project-summaries";
  private static final String SESSION_PROFILES = RESULTS + File.separator + "session-profiles";
  private static final ObjectMapper MAPPER =
      new ObjectMapper().configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);

  void open() {
    new File(SESSION_PROFILES).mkdirs();
    new File(PROJECT_SUMMARIES).mkdirs();
    new File(SESSION_SUMMARIES).mkdirs();
  }

  @SneakyThrows
  void updateProjectSummary(Project project, SessionProfile sessionProfile) {
    String path =
        PROJECT_SUMMARIES
            + File.separator
            + project.getGroupId()
            + "-"
            + project.getArtifactId()
            + ".json";
    MAPPER.writeValue(
        new File(path),
        new ProjectSummary(
            project.getGroupId(), project.getArtifactId(), getSessionSummary(sessionProfile)));
  }

  private SessionSummary getSessionSummary(SessionProfile sessionProfile) {
    return new SessionSummary(
        sessionProfile.getId(),
        sessionProfile.getProject(),
        sessionProfile.getStartTime(),
        sessionProfile.getDuration(),
        sessionProfile.getBranch(),
        sessionProfile.getUsername(),
        sessionProfile.getGoals(),
        sessionProfile.getHostname(),
        sessionProfile.getStatus());
  }

  @SneakyThrows
  void updateSessionSummary(SessionProfile sessionProfile) {
    String path = SESSION_SUMMARIES + File.separator + sessionProfile.getId() + ".json";
    MAPPER.writeValue(new File(path), getSessionSummary(sessionProfile));
  }

  @SneakyThrows
  void updateSessionProfile(SessionProfile sessionProfile) {
    String path = SESSION_PROFILES + File.separator + sessionProfile.getId() + ".json";
    MAPPER.writeValue(new File(path), sessionProfile);
  }

  public List<ProjectSummary> listProjectSummaries() {
    List<ProjectSummary> items = new LinkedList<>();
    for (File file : listJsonFiles(PROJECT_SUMMARIES)) {
      ProjectSummary item = readOrNull(file, ProjectSummary.class);
      if (item != null) {
        items.add(item);
      }
    }
    return items;
  }

  public List<SessionSummary> listSessionSummaries(String groupId, String artifactId) {
    List<SessionSummary> items = new LinkedList<>();
    for (File file : listJsonFiles(SESSION_SUMMARIES)) {
      SessionSummary item = readOrNull(file, SessionSummary.class);
      if (item != null
          && item.getProject() != null
          && groupId.equals(item.getProject().getGroupId())
          && artifactId.equals(item.getProject().getArtifactId())) {
        items.add(item);
      }
    }
    return items;
  }

  private static File[] listJsonFiles(String dir) {
    File[] files = new File(dir).listFiles();
    return files == null ? new File[0] : files;
  }

  private static <T> T readOrNull(File file, Class<T> type) {
    if (file.length() == 0) {
      System.err.println("Skipping empty scan file: " + file.getAbsolutePath());
      return null;
    }
    try {
      return MAPPER.readValue(file, type);
    } catch (Exception e) {
      System.err.println(
          "Skipping unreadable scan file: "
              + file.getAbsolutePath()
              + " ("
              + Objects.toString(e.getMessage(), e.getClass().getSimpleName())
              + ")");
      return null;
    }
  }

  @SneakyThrows
  public SessionProfile getSessionProfile(String id) {
    return MAPPER.readValue(
        new File(SESSION_PROFILES + File.separator + id + ".json"), SessionProfile.class);
  }
}
