package com.streamsets.pipeline.lib;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.client.model.MetricRegistryJson;
import com.streamsets.datacollector.util.Version;
import com.streamsets.pipeline.api.ConfigIssue;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.config.ControlHubConfig;
import com.streamsets.pipeline.lib.startJob.Groups;
import com.streamsets.pipeline.lib.startJob.JobIdConfig;
import com.streamsets.pipeline.lib.startJob.SearchMode;
import com.streamsets.pipeline.lib.startJob.StartJobConfig;
import com.streamsets.pipeline.lib.startJob.StartJobErrors;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.ws.rs.core.Response;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ControlHubApi {
   private static final String CONTAINS_WARNING = "Accepting using job search mode CONTAINS as property com.streamsets.component.controlhub.api.maxLegacyControlHubVersion has been set to {}, being greater than {}, on a Control Hub version {}";
   private static final Logger LOG = LoggerFactory.getLogger(ControlHubApi.class);
   String baseUrl;
   Stage.Context context;
   ControlHubConfig controlHubConfig;
   ControlHubApiRequest controlHubApiRequest;

   public ControlHubApi(String baseUrl, Stage.Context context, ControlHubConfig controlhubConfig) {
      this.baseUrl = baseUrl;
      this.context = context;
      this.controlHubConfig = controlhubConfig;
      this.controlHubApiRequest = new ControlHubApiRequest(this.controlHubConfig, context);
   }

   public List managedStartJobTemplate(String jobId, Map jobTemplateCreationInfo) {
      String jobStartUrl = this.baseUrl + "jobrunner/rest/v1/job/" + jobId + "/createAndStartJobInstances";
      Response response = null;

      try {
         response = this.controlHubApiRequest.postRequest(jobStartUrl, jobTemplateCreationInfo);
      } catch (ControlHubApiException var6) {
         throw new StageException(ControlHubErrors.CONTROL_HUB_13, new Object[]{jobId, var6});
      }

      return (List)response.readEntity(List.class);
   }

   public List managedStartJobTemplateAsync(String jobId, Map queryParams, Map jobTemplateCreationInfo, StartJobConfig conf) {
      String jobStartUrl = this.baseUrl + "jobrunner/rest/v1/job/" + jobId + "/createAndStartJobInstancesAsync";
      Response response = null;

      try {
         response = this.controlHubApiRequest.postRequest(jobStartUrl, queryParams, jobTemplateCreationInfo);
         return this.getJobsInReadyState(response, conf);
      } catch (ControlHubApiException var8) {
         throw new StageException(ControlHubErrors.CONTROL_HUB_13, new Object[]{jobId, var8});
      }
   }

   private @NotNull List getJobsInReadyState(Response response, StartJobConfig conf) {
      List listOfJobs = (List)response.readEntity(List.class);
      List jobInstancesIdList = (List)listOfJobs.stream().map((j) -> {
         return (String)j.get("id");
      }).collect(Collectors.toList());

      while(!jobInstancesIdList.isEmpty()) {
         Map jobsStatusMap = this.getMultipleJobStatus(this.baseUrl, jobInstancesIdList);
         Stream var10000 = jobsStatusMap.keySet().stream();
         Objects.requireNonNull(jobsStatusMap);
         List jobStatusList = (List)var10000.map(jobsStatusMap::get).collect(Collectors.toList());
         boolean allReady = true;
         List updatedActivatingJobsStatus = new ArrayList();
         Iterator var9 = jobStatusList.iterator();

         while(var9.hasNext()) {
            Map jobStatus = (Map)var9.next();
            String status = jobStatus.containsKey("status") ? (String)jobStatus.get("status") : null;
            if ("ACTIVATING".equals(status)) {
               updatedActivatingJobsStatus.add(jobStatus);
               allReady = false;
            }
         }

         if (allReady) {
            return jobStatusList;
         }

         jobInstancesIdList = (List)updatedActivatingJobsStatus.stream().map((j) -> {
            return (String)j.get("jobId");
         }).collect(Collectors.toList());

         try {
            Thread.sleep((long)conf.waitTime);
         } catch (InterruptedException var12) {
            LOG.error("Thread interrupted");
            Thread.currentThread().interrupt();
         }
      }

      return Collections.emptyList();
   }

   public boolean managedResetOffset(String jobId) {
      String resetOffsetUrl = this.baseUrl + "jobrunner/rest/v1/jobs/resetOffset";

      try {
         this.controlHubApiRequest.postRequest(resetOffsetUrl, (List)ImmutableList.of(jobId));
         return true;
      } catch (ControlHubApiException var4) {
         throw new StageException(ControlHubErrors.CONTROL_HUB_14, new Object[]{jobId, var4});
      }
   }

   public List managedWaitForJobCompletion(List jobIdList, long waitTime) {
      List jobStatusList;
      boolean allDone;
      do {
         try {
            Thread.sleep(waitTime);
         } catch (InterruptedException var10) {
            LOG.error("Thread interrupted");
            throw new StageException(ControlHubErrors.CONTROL_HUB_04, new Object[]{var10});
         }

         Map jobStatusMap = this.getMultipleJobStatus(this.baseUrl, jobIdList);
         Stream var10000 = jobStatusMap.keySet().stream();
         Objects.requireNonNull(jobStatusMap);
         jobStatusList = (List)var10000.map(jobStatusMap::get).collect(Collectors.toList());
         allDone = true;

         String status;
         for(Iterator var7 = jobStatusList.iterator(); var7.hasNext(); allDone &= Constants.JOB_SUCCESS_STATES.contains(status) || Constants.JOB_ERROR_STATES.contains(status)) {
            Map jobStatus = (Map)var7.next();
            status = jobStatus.containsKey("status") ? (String)jobStatus.get("status") : null;
         }
      } while(!allDone);

      return jobStatusList;
   }

   private Map getMultipleJobStatus(String baseUrl, List jobInstancesIdList) {
      String jobStatusUrl = baseUrl + "jobrunner/rest/v1/jobs/status";
      Response response = null;

      try {
         response = this.controlHubApiRequest.postRequest(jobStatusUrl, jobInstancesIdList);
      } catch (ControlHubApiException var6) {
         throw new StageException(ControlHubErrors.CONTROL_HUB_10, new Object[]{jobInstancesIdList, var6});
      }

      return (Map)response.readEntity(Map.class);
   }

   public MetricRegistryJson managedGetJobMetrics(String jobId) {
      String jobMetricsUrl = this.baseUrl + "jobrunner/rest/v1/metrics/job/" + jobId;
      Response response = null;

      try {
         response = this.controlHubApiRequest.getRequest(jobMetricsUrl, Collections.emptyMap());
      } catch (ControlHubApiException var5) {
         return null;
      }

      return (MetricRegistryJson)response.readEntity(MetricRegistryJson.class);
   }

   public List managedGetJobs(String jobId, SearchMode searchMode) {
      String fetchJobsUrl = this.baseUrl + "jobrunner/rest/v1/jobs";
      Response response = null;

      try {
         Version controlHubVersion = this.managedGetSCHVersion();
         Version minModernControlHubVersion = new Version("3.24.0");
         Version maxLegacyControlHubVersion = getMaxLegacyControlHubVersion(this.context);
         if (!searchMode.equals(SearchMode.CONTAINS_UNIQUE) && !searchMode.equals(SearchMode.CONTAINS_MULTIPLE)) {
            if (!controlHubVersion.isGreaterOrEqualTo(minModernControlHubVersion)) {
               throw new StageException(StartJobErrors.START_JOB_17, new Object[0]);
            }

            response = this.controlHubApiRequest.getRequest(fetchJobsUrl, ImmutableMap.of("jobSearchOperation", searchMode.toString(), "jobSearchText", jobId));
         } else if (controlHubVersion.isGreaterOrEqualTo(minModernControlHubVersion)) {
            if (!controlHubVersion.isLessOrEqualTo(maxLegacyControlHubVersion)) {
               throw new StageException(StartJobErrors.START_JOB_16, new Object[0]);
            }

            LOG.warn("Accepting using job search mode CONTAINS as property com.streamsets.component.controlhub.api.maxLegacyControlHubVersion has been set to {}, being greater than {}, on a Control Hub version {}", new Object[]{maxLegacyControlHubVersion, minModernControlHubVersion, controlHubVersion});
            response = this.controlHubApiRequest.getRequest(fetchJobsUrl, ImmutableMap.of("filterText", jobId));
         } else {
            response = this.controlHubApiRequest.getRequest(fetchJobsUrl, ImmutableMap.of("filterText", jobId));
         }
      } catch (ControlHubApiException var8) {
         throw new StageException(ControlHubErrors.CONTROL_HUB_11, new Object[]{jobId, searchMode, var8});
      }

      List jobList = (List)response.readEntity(List.class);
      List filteredJobList;
      if (searchMode.equals(SearchMode.CONTAINS_UNIQUE)) {
         if (jobList.isEmpty()) {
            throw new StageException(StartJobErrors.START_JOB_10, new Object[]{jobId});
         }

         if (jobList.size() != 1) {
            LOG.warn(StartJobErrors.START_JOB_19.getMessage(), jobList.size());
         }

         filteredJobList = (List)jobList.stream().filter((job) -> {
            return job.get("name").equals(jobId);
         }).collect(Collectors.toList());
         if (filteredJobList.size() != 1) {
            throw new StageException(StartJobErrors.START_JOB_21, new Object[]{jobList.size()});
         }
      } else {
         if (jobList.isEmpty()) {
            throw new StageException(StartJobErrors.START_JOB_18, new Object[0]);
         }

         int maxStartJobs = getMaxStartJobs(this.context);
         if (jobList.size() > maxStartJobs) {
            throw new StageException(StartJobErrors.START_JOB_20, new Object[]{jobList.size(), maxStartJobs});
         }

         filteredJobList = jobList;
      }

      return filteredJobList;
   }

   public Map managedStartJob(String jobId, Map runtimeParameters) {
      String jobStartUrl = this.baseUrl + "jobrunner/rest/v1/job/" + jobId + "/start";
      Response response = null;

      try {
         response = this.controlHubApiRequest.postRequest(jobStartUrl, runtimeParameters);
      } catch (ControlHubApiException var7) {
         if (var7.getException() instanceof ControlHubTimeoutError) {
            Map jobStatus = this.managedGetJobStatus(jobId);
            if (this.isJobStateSuccess(jobStatus)) {
               LOG.debug("Request timed out but Job started");
               return jobStatus;
            }
         }

         throw new StageException(ControlHubErrors.CONTROL_HUB_12, new Object[]{jobId, var7});
      }

      return (Map)response.readEntity(Map.class);
   }

   public Map managedGetJobStatus(String jobId) {
      String jobStatusUrl = this.baseUrl + "jobrunner/rest/v1/job/" + jobId + "/currentStatus";
      Response response = null;

      try {
         response = this.controlHubApiRequest.getRequest(jobStatusUrl, ImmutableMap.of());
      } catch (ControlHubApiException var5) {
         throw new StageException(ControlHubErrors.CONTROL_HUB_09, new Object[]{jobId, var5});
      }

      return (Map)response.readEntity(Map.class);
   }

   public Version managedGetSCHVersion() {
      String schVersionUrl = this.baseUrl + "rest/v1/server/info";

      Response response;
      try {
         response = this.controlHubApiRequest.getRequest(schVersionUrl, Collections.emptyMap());
      } catch (ControlHubApiException var4) {
         throw new StageException(ControlHubErrors.CONTROL_HUB_20, new Object[]{var4});
      }

      return new Version((String)((HashMap)response.readEntity(HashMap.class)).get("version"));
   }

   boolean isJobStateSuccess(Map jobStatus) {
      String status = jobStatus.containsKey("status") ? (String)jobStatus.get("status") : null;
      String statusColor = jobStatus.containsKey("color") ? (String)jobStatus.get("color") : null;
      return Constants.JOB_SUCCESS_STATES.contains(status) && !"RED".equals(statusColor);
   }

   public static boolean determineJobSuccess(String status, String statusColor) {
      return Constants.JOB_SUCCESS_STATES.contains(status) && !"RED".equals(statusColor);
   }

   public static Version getMaxLegacyControlHubVersion(Stage.Context context) {
      return new Version(context.getConfiguration().get("com.streamsets.component.controlhub.api.maxLegacyControlHubVersion", "3.23.0"));
   }

   public static int getMaxStartJobs(Stage.Context context) {
      return context.getConfiguration().get("com.streamsets.component.controlhub.api.maxStartJobs", 32);
   }

   public void validateSearchModes(List issues, List jobIdConfigList) {
      if (issues.isEmpty() && jobIdConfigList != null) {
         Version controlHubVersion = this.managedGetSCHVersion();
         Version minModernControlHubVersion = new Version("3.24.0");
         Version maxLegacyControlHubVersion = getMaxLegacyControlHubVersion(this.context);
         Iterator var6 = jobIdConfigList.iterator();

         while(true) {
            while(var6.hasNext()) {
               JobIdConfig jobIdConfig = (JobIdConfig)var6.next();
               ConfigIssue issue;
               if (!jobIdConfig.searchMode.equals(SearchMode.CONTAINS_UNIQUE) && !jobIdConfig.searchMode.equals(SearchMode.CONTAINS_MULTIPLE)) {
                  if (controlHubVersion.isLessThan(minModernControlHubVersion)) {
                     issue = this.context.createConfigIssue(Groups.JOB.name(), "conf.jobIdConfigList", StartJobErrors.START_JOB_17, new Object[0]);
                     issues.add(issue);
                  }
               } else if (controlHubVersion.isGreaterOrEqualTo(minModernControlHubVersion)) {
                  if (controlHubVersion.isLessOrEqualTo(maxLegacyControlHubVersion)) {
                     LOG.warn("Accepting using job search mode CONTAINS as property com.streamsets.component.controlhub.api.maxLegacyControlHubVersion has been set to {}, being greater than {}, on a Control Hub version {}", new Object[]{maxLegacyControlHubVersion, minModernControlHubVersion, controlHubVersion});
                  } else {
                     issue = this.context.createConfigIssue(Groups.JOB.name(), "conf.jobIdConfigList", StartJobErrors.START_JOB_16, new Object[0]);
                     issues.add(issue);
                  }
               }
            }

            return;
         }
      }
   }
}
