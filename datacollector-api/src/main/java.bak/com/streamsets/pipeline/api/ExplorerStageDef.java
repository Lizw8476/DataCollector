package com.streamsets.pipeline.api;

import com.streamsets.systemexplorer.api.ExplorerLoader;
import com.streamsets.systemexplorer.api.ExplorerSchema;
import com.streamsets.systemexplorer.api.ExplorerSearcher;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
@java.lang.annotation.Target({ElementType.ANNOTATION_TYPE})
public @interface ExplorerStageDef {
   String type();

   Class schema() default ExplorerSchema.None.class;

   Class loader() default ExplorerLoader.NoOp.class;

   Class searcher() default ExplorerSearcher.NoOp.class;
}
