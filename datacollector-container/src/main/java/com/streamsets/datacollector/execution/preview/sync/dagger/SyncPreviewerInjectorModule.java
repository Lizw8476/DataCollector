package com.streamsets.datacollector.execution.preview.sync.dagger;

import com.streamsets.datacollector.execution.preview.sync.SyncPreviewer;
import dagger.Module;

@Module(
   injects = {SyncPreviewer.class},
   library = true,
   complete = false
)
public class SyncPreviewerInjectorModule {
}
