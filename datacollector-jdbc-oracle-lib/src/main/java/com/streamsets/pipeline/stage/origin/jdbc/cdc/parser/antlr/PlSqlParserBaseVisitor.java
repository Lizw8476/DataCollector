package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr;

import org.antlr.v4.runtime.tree.AbstractParseTreeVisitor;

public class PlSqlParserBaseVisitor extends AbstractParseTreeVisitor implements PlSqlParserVisitor {
   public Object visitSql_script(PlSqlParser.Sql_scriptContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUnit_statement(PlSqlParser.Unit_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDrop_function(PlSqlParser.Drop_functionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_function(PlSqlParser.Alter_functionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_function_body(PlSqlParser.Create_function_bodyContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitParallel_enable_clause(PlSqlParser.Parallel_enable_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPartition_by_clause(PlSqlParser.Partition_by_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitResult_cache_clause(PlSqlParser.Result_cache_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRelies_on_part(PlSqlParser.Relies_on_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitStreaming_clause(PlSqlParser.Streaming_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDrop_package(PlSqlParser.Drop_packageContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_package(PlSqlParser.Alter_packageContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_package(PlSqlParser.Create_packageContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_package_body(PlSqlParser.Create_package_bodyContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPackage_obj_spec(PlSqlParser.Package_obj_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitProcedure_spec(PlSqlParser.Procedure_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFunction_spec(PlSqlParser.Function_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPackage_obj_body(PlSqlParser.Package_obj_bodyContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDrop_procedure(PlSqlParser.Drop_procedureContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_procedure(PlSqlParser.Alter_procedureContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFunction_body(PlSqlParser.Function_bodyContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitProcedure_body(PlSqlParser.Procedure_bodyContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_procedure_body(PlSqlParser.Create_procedure_bodyContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDrop_trigger(PlSqlParser.Drop_triggerContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_trigger(PlSqlParser.Alter_triggerContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_trigger(PlSqlParser.Create_triggerContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTrigger_follows_clause(PlSqlParser.Trigger_follows_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTrigger_when_clause(PlSqlParser.Trigger_when_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSimple_dml_trigger(PlSqlParser.Simple_dml_triggerContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFor_each_row(PlSqlParser.For_each_rowContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCompound_dml_trigger(PlSqlParser.Compound_dml_triggerContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNon_dml_trigger(PlSqlParser.Non_dml_triggerContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTrigger_body(PlSqlParser.Trigger_bodyContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRoutine_clause(PlSqlParser.Routine_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCompound_trigger_block(PlSqlParser.Compound_trigger_blockContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTiming_point_section(PlSqlParser.Timing_point_sectionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNon_dml_event(PlSqlParser.Non_dml_eventContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDml_event_clause(PlSqlParser.Dml_event_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDml_event_element(PlSqlParser.Dml_event_elementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDml_event_nested_clause(PlSqlParser.Dml_event_nested_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitReferencing_clause(PlSqlParser.Referencing_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitReferencing_element(PlSqlParser.Referencing_elementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDrop_type(PlSqlParser.Drop_typeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_type(PlSqlParser.Alter_typeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCompile_type_clause(PlSqlParser.Compile_type_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitReplace_type_clause(PlSqlParser.Replace_type_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_method_spec(PlSqlParser.Alter_method_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_method_element(PlSqlParser.Alter_method_elementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_attribute_definition(PlSqlParser.Alter_attribute_definitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAttribute_definition(PlSqlParser.Attribute_definitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_collection_clauses(PlSqlParser.Alter_collection_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDependent_handling_clause(PlSqlParser.Dependent_handling_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDependent_exceptions_part(PlSqlParser.Dependent_exceptions_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_type(PlSqlParser.Create_typeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitType_definition(PlSqlParser.Type_definitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitObject_type_def(PlSqlParser.Object_type_defContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitObject_as_part(PlSqlParser.Object_as_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitObject_under_part(PlSqlParser.Object_under_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNested_table_type_def(PlSqlParser.Nested_table_type_defContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSqlj_object_type(PlSqlParser.Sqlj_object_typeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitType_body(PlSqlParser.Type_bodyContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitType_body_elements(PlSqlParser.Type_body_elementsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMap_order_func_declaration(PlSqlParser.Map_order_func_declarationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSubprog_decl_in_type(PlSqlParser.Subprog_decl_in_typeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitProc_decl_in_type(PlSqlParser.Proc_decl_in_typeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFunc_decl_in_type(PlSqlParser.Func_decl_in_typeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitConstructor_declaration(PlSqlParser.Constructor_declarationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModifier_clause(PlSqlParser.Modifier_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitObject_member_spec(PlSqlParser.Object_member_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSqlj_object_type_attr(PlSqlParser.Sqlj_object_type_attrContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitElement_spec(PlSqlParser.Element_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitElement_spec_options(PlSqlParser.Element_spec_optionsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSubprogram_spec(PlSqlParser.Subprogram_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOverriding_subprogram_spec(PlSqlParser.Overriding_subprogram_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOverriding_function_spec(PlSqlParser.Overriding_function_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitType_procedure_spec(PlSqlParser.Type_procedure_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitType_function_spec(PlSqlParser.Type_function_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitConstructor_spec(PlSqlParser.Constructor_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMap_order_function_spec(PlSqlParser.Map_order_function_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPragma_clause(PlSqlParser.Pragma_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPragma_elements(PlSqlParser.Pragma_elementsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitType_elements_parameter(PlSqlParser.Type_elements_parameterContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDrop_sequence(PlSqlParser.Drop_sequenceContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_sequence(PlSqlParser.Alter_sequenceContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_session(PlSqlParser.Alter_sessionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_session_set_clause(PlSqlParser.Alter_session_set_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_sequence(PlSqlParser.Create_sequenceContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSequence_spec(PlSqlParser.Sequence_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSequence_start_clause(PlSqlParser.Sequence_start_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_index(PlSqlParser.Create_indexContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCluster_index_clause(PlSqlParser.Cluster_index_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCluster_name(PlSqlParser.Cluster_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTable_index_clause(PlSqlParser.Table_index_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitBitmap_join_index_clause(PlSqlParser.Bitmap_join_index_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIndex_expr(PlSqlParser.Index_exprContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIndex_properties(PlSqlParser.Index_propertiesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDomain_index_clause(PlSqlParser.Domain_index_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLocal_domain_index_clause(PlSqlParser.Local_domain_index_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXmlindex_clause(PlSqlParser.Xmlindex_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLocal_xmlindex_clause(PlSqlParser.Local_xmlindex_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitGlobal_partitioned_index(PlSqlParser.Global_partitioned_indexContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIndex_partitioning_clause(PlSqlParser.Index_partitioning_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLocal_partitioned_index(PlSqlParser.Local_partitioned_indexContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOn_range_partitioned_table(PlSqlParser.On_range_partitioned_tableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOn_list_partitioned_table(PlSqlParser.On_list_partitioned_tableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPartitioned_table(PlSqlParser.Partitioned_tableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOn_hash_partitioned_table(PlSqlParser.On_hash_partitioned_tableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOn_hash_partitioned_clause(PlSqlParser.On_hash_partitioned_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOn_comp_partitioned_table(PlSqlParser.On_comp_partitioned_tableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOn_comp_partitioned_clause(PlSqlParser.On_comp_partitioned_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIndex_subpartition_clause(PlSqlParser.Index_subpartition_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIndex_subpartition_subclause(PlSqlParser.Index_subpartition_subclauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOdci_parameters(PlSqlParser.Odci_parametersContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIndextype(PlSqlParser.IndextypeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_index(PlSqlParser.Alter_indexContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_index_ops_set1(PlSqlParser.Alter_index_ops_set1Context ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_index_ops_set2(PlSqlParser.Alter_index_ops_set2Context ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitVisible_or_invisible(PlSqlParser.Visible_or_invisibleContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMonitoring_nomonitoring(PlSqlParser.Monitoring_nomonitoringContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRebuild_clause(PlSqlParser.Rebuild_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_index_partitioning(PlSqlParser.Alter_index_partitioningContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModify_index_default_attrs(PlSqlParser.Modify_index_default_attrsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAdd_hash_index_partition(PlSqlParser.Add_hash_index_partitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCoalesce_index_partition(PlSqlParser.Coalesce_index_partitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModify_index_partition(PlSqlParser.Modify_index_partitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModify_index_partitions_ops(PlSqlParser.Modify_index_partitions_opsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRename_index_partition(PlSqlParser.Rename_index_partitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDrop_index_partition(PlSqlParser.Drop_index_partitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSplit_index_partition(PlSqlParser.Split_index_partitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIndex_partition_description(PlSqlParser.Index_partition_descriptionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModify_index_subpartition(PlSqlParser.Modify_index_subpartitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPartition_name_old(PlSqlParser.Partition_name_oldContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNew_partition_name(PlSqlParser.New_partition_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNew_index_name(PlSqlParser.New_index_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_user(PlSqlParser.Create_userContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_user(PlSqlParser.Alter_userContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_identified_by(PlSqlParser.Alter_identified_byContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIdentified_by(PlSqlParser.Identified_byContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIdentified_other_clause(PlSqlParser.Identified_other_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUser_tablespace_clause(PlSqlParser.User_tablespace_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitQuota_clause(PlSqlParser.Quota_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitProfile_clause(PlSqlParser.Profile_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRole_clause(PlSqlParser.Role_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUser_default_role_clause(PlSqlParser.User_default_role_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPassword_expire_clause(PlSqlParser.Password_expire_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUser_lock_clause(PlSqlParser.User_lock_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUser_editions_clause(PlSqlParser.User_editions_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_user_editions_clause(PlSqlParser.Alter_user_editions_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitProxy_clause(PlSqlParser.Proxy_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitContainer_names(PlSqlParser.Container_namesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSet_container_data(PlSqlParser.Set_container_dataContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAdd_rem_container_data(PlSqlParser.Add_rem_container_dataContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitContainer_data_clause(PlSqlParser.Container_data_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAnalyze(PlSqlParser.AnalyzeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPartition_extention_clause(PlSqlParser.Partition_extention_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitValidation_clauses(PlSqlParser.Validation_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCompute_clauses(PlSqlParser.Compute_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFor_clause(PlSqlParser.For_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOnline_or_offline(PlSqlParser.Online_or_offlineContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitInto_clause1(PlSqlParser.Into_clause1Context ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPartition_key_value(PlSqlParser.Partition_key_valueContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSubpartition_key_value(PlSqlParser.Subpartition_key_valueContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAssociate_statistics(PlSqlParser.Associate_statisticsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitColumn_association(PlSqlParser.Column_associationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFunction_association(PlSqlParser.Function_associationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIndextype_name(PlSqlParser.Indextype_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUsing_statistics_type(PlSqlParser.Using_statistics_typeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitStatistics_type_name(PlSqlParser.Statistics_type_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDefault_cost_clause(PlSqlParser.Default_cost_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCpu_cost(PlSqlParser.Cpu_costContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIo_cost(PlSqlParser.Io_costContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNetwork_cost(PlSqlParser.Network_costContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDefault_selectivity_clause(PlSqlParser.Default_selectivity_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDefault_selectivity(PlSqlParser.Default_selectivityContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitStorage_table_clause(PlSqlParser.Storage_table_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUnified_auditing(PlSqlParser.Unified_auditingContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPolicy_name(PlSqlParser.Policy_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAudit_traditional(PlSqlParser.Audit_traditionalContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAudit_direct_path(PlSqlParser.Audit_direct_pathContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAudit_container_clause(PlSqlParser.Audit_container_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAudit_operation_clause(PlSqlParser.Audit_operation_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAuditing_by_clause(PlSqlParser.Auditing_by_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAudit_user(PlSqlParser.Audit_userContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAudit_schema_object_clause(PlSqlParser.Audit_schema_object_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSql_operation(PlSqlParser.Sql_operationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAuditing_on_clause(PlSqlParser.Auditing_on_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModel_name(PlSqlParser.Model_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitObject_name(PlSqlParser.Object_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitProfile_name(PlSqlParser.Profile_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSql_statement_shortcut(PlSqlParser.Sql_statement_shortcutContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDrop_index(PlSqlParser.Drop_indexContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRename_object(PlSqlParser.Rename_objectContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitGrant_statement(PlSqlParser.Grant_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitContainer_clause(PlSqlParser.Container_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_directory(PlSqlParser.Create_directoryContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDirectory_name(PlSqlParser.Directory_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDirectory_path(PlSqlParser.Directory_pathContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_library(PlSqlParser.Alter_libraryContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLibrary_editionable(PlSqlParser.Library_editionableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLibrary_debug(PlSqlParser.Library_debugContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCompiler_parameters_clause(PlSqlParser.Compiler_parameters_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitParameter_value(PlSqlParser.Parameter_valueContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLibrary_name(PlSqlParser.Library_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_view(PlSqlParser.Alter_viewContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_view_editionable(PlSqlParser.Alter_view_editionableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_view(PlSqlParser.Create_viewContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitView_options(PlSqlParser.View_optionsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitView_alias_constraint(PlSqlParser.View_alias_constraintContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitObject_view_clause(PlSqlParser.Object_view_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitInline_constraint(PlSqlParser.Inline_constraintContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitInline_ref_constraint(PlSqlParser.Inline_ref_constraintContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOut_of_line_ref_constraint(PlSqlParser.Out_of_line_ref_constraintContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOut_of_line_constraint(PlSqlParser.Out_of_line_constraintContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitConstraint_state(PlSqlParser.Constraint_stateContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_tablespace(PlSqlParser.Alter_tablespaceContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDatafile_tempfile_clauses(PlSqlParser.Datafile_tempfile_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTablespace_logging_clauses(PlSqlParser.Tablespace_logging_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTablespace_group_clause(PlSqlParser.Tablespace_group_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTablespace_group_name(PlSqlParser.Tablespace_group_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTablespace_state_clauses(PlSqlParser.Tablespace_state_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFlashback_mode_clause(PlSqlParser.Flashback_mode_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNew_tablespace_name(PlSqlParser.New_tablespace_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_tablespace(PlSqlParser.Create_tablespaceContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPermanent_tablespace_clause(PlSqlParser.Permanent_tablespace_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTablespace_encryption_spec(PlSqlParser.Tablespace_encryption_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLogging_clause(PlSqlParser.Logging_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitExtent_management_clause(PlSqlParser.Extent_management_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSegment_management_clause(PlSqlParser.Segment_management_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTemporary_tablespace_clause(PlSqlParser.Temporary_tablespace_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUndo_tablespace_clause(PlSqlParser.Undo_tablespace_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTablespace_retention_clause(PlSqlParser.Tablespace_retention_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDatafile_specification(PlSqlParser.Datafile_specificationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTempfile_specification(PlSqlParser.Tempfile_specificationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDatafile_tempfile_spec(PlSqlParser.Datafile_tempfile_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRedo_log_file_spec(PlSqlParser.Redo_log_file_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAutoextend_clause(PlSqlParser.Autoextend_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMaxsize_clause(PlSqlParser.Maxsize_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitBuild_clause(PlSqlParser.Build_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitParallel_clause(PlSqlParser.Parallel_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_materialized_view(PlSqlParser.Alter_materialized_viewContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_mv_option1(PlSqlParser.Alter_mv_option1Context ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_mv_refresh(PlSqlParser.Alter_mv_refreshContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRollback_segment(PlSqlParser.Rollback_segmentContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModify_mv_column_clause(PlSqlParser.Modify_mv_column_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_materialized_view_log(PlSqlParser.Alter_materialized_view_logContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAdd_mv_log_column_clause(PlSqlParser.Add_mv_log_column_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMove_mv_log_clause(PlSqlParser.Move_mv_log_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMv_log_augmentation(PlSqlParser.Mv_log_augmentationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDatetime_expr(PlSqlParser.Datetime_exprContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitInterval_expr(PlSqlParser.Interval_exprContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSynchronous_or_asynchronous(PlSqlParser.Synchronous_or_asynchronousContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIncluding_or_excluding(PlSqlParser.Including_or_excludingContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_materialized_view_log(PlSqlParser.Create_materialized_view_logContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNew_values_clause(PlSqlParser.New_values_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMv_log_purge_clause(PlSqlParser.Mv_log_purge_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_materialized_view(PlSqlParser.Create_materialized_viewContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_mv_refresh(PlSqlParser.Create_mv_refreshContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_context(PlSqlParser.Create_contextContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOracle_namespace(PlSqlParser.Oracle_namespaceContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_cluster(PlSqlParser.Create_clusterContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_table(PlSqlParser.Create_tableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXmltype_table(PlSqlParser.Xmltype_tableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXmltype_virtual_columns(PlSqlParser.Xmltype_virtual_columnsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXmltype_column_properties(PlSqlParser.Xmltype_column_propertiesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXmltype_storage(PlSqlParser.Xmltype_storageContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXmlschema_spec(PlSqlParser.Xmlschema_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitObject_table(PlSqlParser.Object_tableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOid_index_clause(PlSqlParser.Oid_index_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOid_clause(PlSqlParser.Oid_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitObject_properties(PlSqlParser.Object_propertiesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitObject_table_substitution(PlSqlParser.Object_table_substitutionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRelational_table(PlSqlParser.Relational_tableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRelational_property(PlSqlParser.Relational_propertyContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTable_partitioning_clauses(PlSqlParser.Table_partitioning_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRange_partitions(PlSqlParser.Range_partitionsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitList_partitions(PlSqlParser.List_partitionsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitHash_partitions(PlSqlParser.Hash_partitionsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIndividual_hash_partitions(PlSqlParser.Individual_hash_partitionsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitHash_partitions_by_quantity(PlSqlParser.Hash_partitions_by_quantityContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitHash_partition_quantity(PlSqlParser.Hash_partition_quantityContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitComposite_range_partitions(PlSqlParser.Composite_range_partitionsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitComposite_list_partitions(PlSqlParser.Composite_list_partitionsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitComposite_hash_partitions(PlSqlParser.Composite_hash_partitionsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitReference_partitioning(PlSqlParser.Reference_partitioningContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitReference_partition_desc(PlSqlParser.Reference_partition_descContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSystem_partitioning(PlSqlParser.System_partitioningContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRange_partition_desc(PlSqlParser.Range_partition_descContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitList_partition_desc(PlSqlParser.List_partition_descContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSubpartition_template(PlSqlParser.Subpartition_templateContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitHash_subpartition_quantity(PlSqlParser.Hash_subpartition_quantityContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSubpartition_by_range(PlSqlParser.Subpartition_by_rangeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSubpartition_by_list(PlSqlParser.Subpartition_by_listContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSubpartition_by_hash(PlSqlParser.Subpartition_by_hashContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSubpartition_name(PlSqlParser.Subpartition_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRange_subpartition_desc(PlSqlParser.Range_subpartition_descContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitList_subpartition_desc(PlSqlParser.List_subpartition_descContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIndividual_hash_subparts(PlSqlParser.Individual_hash_subpartsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitHash_subparts_by_quantity(PlSqlParser.Hash_subparts_by_quantityContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRange_values_clause(PlSqlParser.Range_values_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitList_values_clause(PlSqlParser.List_values_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTable_partition_description(PlSqlParser.Table_partition_descriptionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPartitioning_storage_clause(PlSqlParser.Partitioning_storage_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLob_partitioning_storage(PlSqlParser.Lob_partitioning_storageContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDatatype_null_enable(PlSqlParser.Datatype_null_enableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSize_clause(PlSqlParser.Size_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTable_compression(PlSqlParser.Table_compressionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPhysical_attributes_clause(PlSqlParser.Physical_attributes_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitStorage_clause(PlSqlParser.Storage_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDeferred_segment_creation(PlSqlParser.Deferred_segment_creationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSegment_attributes_clause(PlSqlParser.Segment_attributes_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPhysical_properties(PlSqlParser.Physical_propertiesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOrganization(PlSqlParser.OrganizationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitString_to_discard(PlSqlParser.String_to_discardContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRow_movement_clause(PlSqlParser.Row_movement_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFlashback_archive_clause(PlSqlParser.Flashback_archive_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLog_grp(PlSqlParser.Log_grpContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSupplemental_table_logging(PlSqlParser.Supplemental_table_loggingContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSupplemental_log_grp_clause(PlSqlParser.Supplemental_log_grp_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSupplemental_id_key_clause(PlSqlParser.Supplemental_id_key_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAllocate_extent_clause(PlSqlParser.Allocate_extent_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDeallocate_unused_clause(PlSqlParser.Deallocate_unused_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitShrink_clause(PlSqlParser.Shrink_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRecords_per_block_clause(PlSqlParser.Records_per_block_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUpgrade_table_clause(PlSqlParser.Upgrade_table_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTruncate_table(PlSqlParser.Truncate_tableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDrop_table(PlSqlParser.Drop_tableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDrop_view(PlSqlParser.Drop_viewContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitComment_on_column(PlSqlParser.Comment_on_columnContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitEnable_or_disable(PlSqlParser.Enable_or_disableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAllow_or_disallow(PlSqlParser.Allow_or_disallowContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_synonym(PlSqlParser.Create_synonymContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitComment_on_table(PlSqlParser.Comment_on_tableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitComment_on_materialized(PlSqlParser.Comment_on_materializedContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_cluster(PlSqlParser.Alter_clusterContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCache_or_nocache(PlSqlParser.Cache_or_nocacheContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDatabase_name(PlSqlParser.Database_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_database(PlSqlParser.Alter_databaseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitStartup_clauses(PlSqlParser.Startup_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitResetlogs_or_noresetlogs(PlSqlParser.Resetlogs_or_noresetlogsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUpgrade_or_downgrade(PlSqlParser.Upgrade_or_downgradeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRecovery_clauses(PlSqlParser.Recovery_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitBegin_or_end(PlSqlParser.Begin_or_endContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitGeneral_recovery(PlSqlParser.General_recoveryContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFull_database_recovery(PlSqlParser.Full_database_recoveryContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPartial_database_recovery(PlSqlParser.Partial_database_recoveryContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPartial_database_recovery_10g(PlSqlParser.Partial_database_recovery_10gContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitManaged_standby_recovery(PlSqlParser.Managed_standby_recoveryContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDb_name(PlSqlParser.Db_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDatabase_file_clauses(PlSqlParser.Database_file_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCreate_datafile_clause(PlSqlParser.Create_datafile_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_datafile_clause(PlSqlParser.Alter_datafile_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_tempfile_clause(PlSqlParser.Alter_tempfile_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLogfile_clauses(PlSqlParser.Logfile_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAdd_logfile_clauses(PlSqlParser.Add_logfile_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLog_file_group(PlSqlParser.Log_file_groupContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDrop_logfile_clauses(PlSqlParser.Drop_logfile_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSwitch_logfile_clause(PlSqlParser.Switch_logfile_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSupplemental_db_logging(PlSqlParser.Supplemental_db_loggingContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAdd_or_drop(PlSqlParser.Add_or_dropContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSupplemental_plsql_clause(PlSqlParser.Supplemental_plsql_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLogfile_descriptor(PlSqlParser.Logfile_descriptorContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitControlfile_clauses(PlSqlParser.Controlfile_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTrace_file_clause(PlSqlParser.Trace_file_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitStandby_database_clauses(PlSqlParser.Standby_database_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitActivate_standby_db_clause(PlSqlParser.Activate_standby_db_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMaximize_standby_db_clause(PlSqlParser.Maximize_standby_db_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRegister_logfile_clause(PlSqlParser.Register_logfile_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCommit_switchover_clause(PlSqlParser.Commit_switchover_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitStart_standby_clause(PlSqlParser.Start_standby_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitStop_standby_clause(PlSqlParser.Stop_standby_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitConvert_database_clause(PlSqlParser.Convert_database_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDefault_settings_clause(PlSqlParser.Default_settings_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSet_time_zone_clause(PlSqlParser.Set_time_zone_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitInstance_clauses(PlSqlParser.Instance_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSecurity_clause(PlSqlParser.Security_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDomain(PlSqlParser.DomainContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDatabase(PlSqlParser.DatabaseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitEdition_name(PlSqlParser.Edition_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFilenumber(PlSqlParser.FilenumberContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFilename(PlSqlParser.FilenameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_table(PlSqlParser.Alter_tableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_table_properties(PlSqlParser.Alter_table_propertiesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_table_partitioning(PlSqlParser.Alter_table_partitioningContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAdd_table_partition(PlSqlParser.Add_table_partitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDrop_table_partition(PlSqlParser.Drop_table_partitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMerge_table_partition(PlSqlParser.Merge_table_partitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModify_table_partition(PlSqlParser.Modify_table_partitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSplit_table_partition(PlSqlParser.Split_table_partitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTruncate_table_partition(PlSqlParser.Truncate_table_partitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitExchange_table_partition(PlSqlParser.Exchange_table_partitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCoalesce_table_partition(PlSqlParser.Coalesce_table_partitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_interval_partition(PlSqlParser.Alter_interval_partitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPartition_extended_names(PlSqlParser.Partition_extended_namesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSubpartition_extended_names(PlSqlParser.Subpartition_extended_namesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_table_properties_1(PlSqlParser.Alter_table_properties_1Context ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_iot_clauses(PlSqlParser.Alter_iot_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_mapping_table_clause(PlSqlParser.Alter_mapping_table_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_overflow_clause(PlSqlParser.Alter_overflow_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAdd_overflow_clause(PlSqlParser.Add_overflow_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUpdate_index_clauses(PlSqlParser.Update_index_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUpdate_global_index_clause(PlSqlParser.Update_global_index_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUpdate_all_indexes_clause(PlSqlParser.Update_all_indexes_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUpdate_all_indexes_index_clause(PlSqlParser.Update_all_indexes_index_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUpdate_index_partition(PlSqlParser.Update_index_partitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUpdate_index_subpartition(PlSqlParser.Update_index_subpartitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitEnable_disable_clause(PlSqlParser.Enable_disable_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUsing_index_clause(PlSqlParser.Using_index_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIndex_attributes(PlSqlParser.Index_attributesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSort_or_nosort(PlSqlParser.Sort_or_nosortContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitExceptions_clause(PlSqlParser.Exceptions_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_external_table(PlSqlParser.Alter_external_tableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMove_table_clause(PlSqlParser.Move_table_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIndex_org_table_clause(PlSqlParser.Index_org_table_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMapping_table_clause(PlSqlParser.Mapping_table_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitKey_compression(PlSqlParser.Key_compressionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIndex_org_overflow_clause(PlSqlParser.Index_org_overflow_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitColumn_clauses(PlSqlParser.Column_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModify_collection_retrieval(PlSqlParser.Modify_collection_retrievalContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCollection_item(PlSqlParser.Collection_itemContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRename_column_clause(PlSqlParser.Rename_column_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOld_column_name(PlSqlParser.Old_column_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNew_column_name(PlSqlParser.New_column_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAdd_modify_drop_column_clauses(PlSqlParser.Add_modify_drop_column_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDrop_column_clause(PlSqlParser.Drop_column_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModify_column_clauses(PlSqlParser.Modify_column_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModify_col_properties(PlSqlParser.Modify_col_propertiesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModify_col_substitutable(PlSqlParser.Modify_col_substitutableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAdd_column_clause(PlSqlParser.Add_column_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAlter_varray_col_properties(PlSqlParser.Alter_varray_col_propertiesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitVarray_col_properties(PlSqlParser.Varray_col_propertiesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitVarray_storage_clause(PlSqlParser.Varray_storage_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLob_segname(PlSqlParser.Lob_segnameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLob_item(PlSqlParser.Lob_itemContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLob_storage_parameters(PlSqlParser.Lob_storage_parametersContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLob_storage_clause(PlSqlParser.Lob_storage_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModify_lob_storage_clause(PlSqlParser.Modify_lob_storage_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModify_lob_parameters(PlSqlParser.Modify_lob_parametersContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLob_parameters(PlSqlParser.Lob_parametersContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLob_deduplicate_clause(PlSqlParser.Lob_deduplicate_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLob_compression_clause(PlSqlParser.Lob_compression_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLob_retention_clause(PlSqlParser.Lob_retention_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitEncryption_spec(PlSqlParser.Encryption_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTablespace(PlSqlParser.TablespaceContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitVarray_item(PlSqlParser.Varray_itemContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitColumn_properties(PlSqlParser.Column_propertiesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPeriod_definition(PlSqlParser.Period_definitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitStart_time_column(PlSqlParser.Start_time_columnContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitEnd_time_column(PlSqlParser.End_time_columnContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitColumn_definition(PlSqlParser.Column_definitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitVirtual_column_definition(PlSqlParser.Virtual_column_definitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitVirtual_statistics_column_definition(PlSqlParser.Virtual_statistics_column_definitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAutogenerated_sequence_definition(PlSqlParser.Autogenerated_sequence_definitionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOut_of_line_part_storage(PlSqlParser.Out_of_line_part_storageContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNested_table_col_properties(PlSqlParser.Nested_table_col_propertiesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNested_item(PlSqlParser.Nested_itemContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSubstitutable_column_clause(PlSqlParser.Substitutable_column_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPartition_name(PlSqlParser.Partition_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSupplemental_logging_props(PlSqlParser.Supplemental_logging_propsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitColumn_or_attribute(PlSqlParser.Column_or_attributeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitObject_type_col_properties(PlSqlParser.Object_type_col_propertiesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitConstraint_clauses(PlSqlParser.Constraint_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOld_constraint_name(PlSqlParser.Old_constraint_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNew_constraint_name(PlSqlParser.New_constraint_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDrop_constraint_clause(PlSqlParser.Drop_constraint_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDrop_primary_key_or_unique_or_generic_clause(PlSqlParser.Drop_primary_key_or_unique_or_generic_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAdd_constraint(PlSqlParser.Add_constraintContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAdd_constraint_clause(PlSqlParser.Add_constraint_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCheck_constraint(PlSqlParser.Check_constraintContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDrop_constraint(PlSqlParser.Drop_constraintContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitEnable_constraint(PlSqlParser.Enable_constraintContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDisable_constraint(PlSqlParser.Disable_constraintContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitForeign_key_clause(PlSqlParser.Foreign_key_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitReferences_clause(PlSqlParser.References_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOn_delete_clause(PlSqlParser.On_delete_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUnique_key_clause(PlSqlParser.Unique_key_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPrimary_key_clause(PlSqlParser.Primary_key_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAnonymous_block(PlSqlParser.Anonymous_blockContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitInvoker_rights_clause(PlSqlParser.Invoker_rights_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCall_spec(PlSqlParser.Call_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitJava_spec(PlSqlParser.Java_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitC_spec(PlSqlParser.C_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitC_agent_in_clause(PlSqlParser.C_agent_in_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitC_parameters_clause(PlSqlParser.C_parameters_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitParameter(PlSqlParser.ParameterContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDefault_value_part(PlSqlParser.Default_value_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSeq_of_declare_specs(PlSqlParser.Seq_of_declare_specsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDeclare_spec(PlSqlParser.Declare_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitVariable_declaration(PlSqlParser.Variable_declarationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSubtype_declaration(PlSqlParser.Subtype_declarationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCursor_declaration(PlSqlParser.Cursor_declarationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitParameter_spec(PlSqlParser.Parameter_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitException_declaration(PlSqlParser.Exception_declarationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPragma_declaration(PlSqlParser.Pragma_declarationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRecord_type_def(PlSqlParser.Record_type_defContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitField_spec(PlSqlParser.Field_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRef_cursor_type_def(PlSqlParser.Ref_cursor_type_defContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitType_declaration(PlSqlParser.Type_declarationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTable_type_def(PlSqlParser.Table_type_defContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTable_indexed_by_part(PlSqlParser.Table_indexed_by_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitVarray_type_def(PlSqlParser.Varray_type_defContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSeq_of_statements(PlSqlParser.Seq_of_statementsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLabel_declaration(PlSqlParser.Label_declarationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitStatement(PlSqlParser.StatementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSwallow_to_semi(PlSqlParser.Swallow_to_semiContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAssignment_statement(PlSqlParser.Assignment_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitContinue_statement(PlSqlParser.Continue_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitExit_statement(PlSqlParser.Exit_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitGoto_statement(PlSqlParser.Goto_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIf_statement(PlSqlParser.If_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitElsif_part(PlSqlParser.Elsif_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitElse_part(PlSqlParser.Else_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLoop_statement(PlSqlParser.Loop_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCursor_loop_param(PlSqlParser.Cursor_loop_paramContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitForall_statement(PlSqlParser.Forall_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitBounds_clause(PlSqlParser.Bounds_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitBetween_bound(PlSqlParser.Between_boundContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLower_bound(PlSqlParser.Lower_boundContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUpper_bound(PlSqlParser.Upper_boundContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNull_statement(PlSqlParser.Null_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRaise_statement(PlSqlParser.Raise_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitReturn_statement(PlSqlParser.Return_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFunction_call(PlSqlParser.Function_callContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitProcedure_call(PlSqlParser.Procedure_callContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPipe_row_statement(PlSqlParser.Pipe_row_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitBody(PlSqlParser.BodyContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitException_handler(PlSqlParser.Exception_handlerContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTrigger_block(PlSqlParser.Trigger_blockContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitBlock(PlSqlParser.BlockContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSql_statement(PlSqlParser.Sql_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitExecute_immediate(PlSqlParser.Execute_immediateContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDynamic_returning_clause(PlSqlParser.Dynamic_returning_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitData_manipulation_language_statements(PlSqlParser.Data_manipulation_language_statementsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCursor_manipulation_statements(PlSqlParser.Cursor_manipulation_statementsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitClose_statement(PlSqlParser.Close_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOpen_statement(PlSqlParser.Open_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFetch_statement(PlSqlParser.Fetch_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOpen_for_statement(PlSqlParser.Open_for_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTransaction_control_statements(PlSqlParser.Transaction_control_statementsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSet_transaction_command(PlSqlParser.Set_transaction_commandContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSet_constraint_command(PlSqlParser.Set_constraint_commandContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCommit_statement(PlSqlParser.Commit_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitWrite_clause(PlSqlParser.Write_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRollback_statement(PlSqlParser.Rollback_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSavepoint_statement(PlSqlParser.Savepoint_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitExplain_statement(PlSqlParser.Explain_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSelect_only_statement(PlSqlParser.Select_only_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSelect_statement(PlSqlParser.Select_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSubquery_factoring_clause(PlSqlParser.Subquery_factoring_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFactoring_element(PlSqlParser.Factoring_elementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSearch_clause(PlSqlParser.Search_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCycle_clause(PlSqlParser.Cycle_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSubquery(PlSqlParser.SubqueryContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSubquery_basic_elements(PlSqlParser.Subquery_basic_elementsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSubquery_operation_part(PlSqlParser.Subquery_operation_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitQuery_block(PlSqlParser.Query_blockContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSelected_list(PlSqlParser.Selected_listContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFrom_clause(PlSqlParser.From_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSelect_list_elements(PlSqlParser.Select_list_elementsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTable_ref_list(PlSqlParser.Table_ref_listContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTable_ref(PlSqlParser.Table_refContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTable_ref_aux(PlSqlParser.Table_ref_auxContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTable_ref_aux_internal_one(PlSqlParser.Table_ref_aux_internal_oneContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTable_ref_aux_internal_two(PlSqlParser.Table_ref_aux_internal_twoContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTable_ref_aux_internal_three(PlSqlParser.Table_ref_aux_internal_threeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitJoin_clause(PlSqlParser.Join_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitJoin_on_part(PlSqlParser.Join_on_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitJoin_using_part(PlSqlParser.Join_using_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOuter_join_type(PlSqlParser.Outer_join_typeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitQuery_partition_clause(PlSqlParser.Query_partition_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFlashback_query_clause(PlSqlParser.Flashback_query_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPivot_clause(PlSqlParser.Pivot_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPivot_element(PlSqlParser.Pivot_elementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPivot_for_clause(PlSqlParser.Pivot_for_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPivot_in_clause(PlSqlParser.Pivot_in_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPivot_in_clause_element(PlSqlParser.Pivot_in_clause_elementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPivot_in_clause_elements(PlSqlParser.Pivot_in_clause_elementsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUnpivot_clause(PlSqlParser.Unpivot_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUnpivot_in_clause(PlSqlParser.Unpivot_in_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUnpivot_in_elements(PlSqlParser.Unpivot_in_elementsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitHierarchical_query_clause(PlSqlParser.Hierarchical_query_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitStart_part(PlSqlParser.Start_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitGroup_by_clause(PlSqlParser.Group_by_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitGroup_by_elements(PlSqlParser.Group_by_elementsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRollup_cube_clause(PlSqlParser.Rollup_cube_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitGrouping_sets_clause(PlSqlParser.Grouping_sets_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitGrouping_sets_elements(PlSqlParser.Grouping_sets_elementsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitHaving_clause(PlSqlParser.Having_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModel_clause(PlSqlParser.Model_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCell_reference_options(PlSqlParser.Cell_reference_optionsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitReturn_rows_clause(PlSqlParser.Return_rows_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitReference_model(PlSqlParser.Reference_modelContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMain_model(PlSqlParser.Main_modelContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModel_column_clauses(PlSqlParser.Model_column_clausesContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModel_column_partition_part(PlSqlParser.Model_column_partition_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModel_column_list(PlSqlParser.Model_column_listContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModel_column(PlSqlParser.Model_columnContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModel_rules_clause(PlSqlParser.Model_rules_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModel_rules_part(PlSqlParser.Model_rules_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModel_rules_element(PlSqlParser.Model_rules_elementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCell_assignment(PlSqlParser.Cell_assignmentContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModel_iterate_clause(PlSqlParser.Model_iterate_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUntil_part(PlSqlParser.Until_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOrder_by_clause(PlSqlParser.Order_by_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOrder_by_elements(PlSqlParser.Order_by_elementsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOffset_clause(PlSqlParser.Offset_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFetch_clause(PlSqlParser.Fetch_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFor_update_clause(PlSqlParser.For_update_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFor_update_of_part(PlSqlParser.For_update_of_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFor_update_options(PlSqlParser.For_update_optionsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUpdate_statement(PlSqlParser.Update_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUpdate_set_clause(PlSqlParser.Update_set_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitColumn_based_update_set_clause(PlSqlParser.Column_based_update_set_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDelete_statement(PlSqlParser.Delete_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitInsert_statement(PlSqlParser.Insert_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSingle_table_insert(PlSqlParser.Single_table_insertContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMulti_table_insert(PlSqlParser.Multi_table_insertContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMulti_table_element(PlSqlParser.Multi_table_elementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitConditional_insert_clause(PlSqlParser.Conditional_insert_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitConditional_insert_when_part(PlSqlParser.Conditional_insert_when_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitConditional_insert_else_part(PlSqlParser.Conditional_insert_else_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitInsert_into_clause(PlSqlParser.Insert_into_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitValues_clause(PlSqlParser.Values_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMerge_statement(PlSqlParser.Merge_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMerge_update_clause(PlSqlParser.Merge_update_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMerge_element(PlSqlParser.Merge_elementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMerge_update_delete_part(PlSqlParser.Merge_update_delete_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMerge_insert_clause(PlSqlParser.Merge_insert_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSelected_tableview(PlSqlParser.Selected_tableviewContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLock_table_statement(PlSqlParser.Lock_table_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitWait_nowait_part(PlSqlParser.Wait_nowait_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLock_table_element(PlSqlParser.Lock_table_elementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLock_mode(PlSqlParser.Lock_modeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitGeneral_table_ref(PlSqlParser.General_table_refContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitStatic_returning_clause(PlSqlParser.Static_returning_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitError_logging_clause(PlSqlParser.Error_logging_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitError_logging_into_part(PlSqlParser.Error_logging_into_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitError_logging_reject_part(PlSqlParser.Error_logging_reject_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDml_table_expression_clause(PlSqlParser.Dml_table_expression_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTable_collection_expression(PlSqlParser.Table_collection_expressionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSubquery_restriction_clause(PlSqlParser.Subquery_restriction_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSample_clause(PlSqlParser.Sample_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSeed_part(PlSqlParser.Seed_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCondition(PlSqlParser.ConditionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitJson_condition(PlSqlParser.Json_conditionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitExpressions(PlSqlParser.ExpressionsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitExpression(PlSqlParser.ExpressionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCursor_expression(PlSqlParser.Cursor_expressionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLogical_expression(PlSqlParser.Logical_expressionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUnary_logical_expression(PlSqlParser.Unary_logical_expressionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLogical_operation(PlSqlParser.Logical_operationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMultiset_expression(PlSqlParser.Multiset_expressionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRelational_expression(PlSqlParser.Relational_expressionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCompound_expression(PlSqlParser.Compound_expressionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRelational_operator(PlSqlParser.Relational_operatorContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIn_elements(PlSqlParser.In_elementsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitBetween_elements(PlSqlParser.Between_elementsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitConcatenation(PlSqlParser.ConcatenationContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitInterval_expression(PlSqlParser.Interval_expressionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModel_expression(PlSqlParser.Model_expressionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitModel_expression_element(PlSqlParser.Model_expression_elementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSingle_column_for_loop(PlSqlParser.Single_column_for_loopContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMulti_column_for_loop(PlSqlParser.Multi_column_for_loopContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUnary_expression(PlSqlParser.Unary_expressionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCase_statement(PlSqlParser.Case_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSimple_case_statement(PlSqlParser.Simple_case_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSimple_case_when_part(PlSqlParser.Simple_case_when_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSearched_case_statement(PlSqlParser.Searched_case_statementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSearched_case_when_part(PlSqlParser.Searched_case_when_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCase_else_part(PlSqlParser.Case_else_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAtom(PlSqlParser.AtomContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitQuantified_expression(PlSqlParser.Quantified_expressionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitString_function(PlSqlParser.String_functionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitStandard_function(PlSqlParser.Standard_functionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLiteral(PlSqlParser.LiteralContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPartition_literal(PlSqlParser.Partition_literalContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNumeric_function_wrapper(PlSqlParser.Numeric_function_wrapperContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNumeric_function(PlSqlParser.Numeric_functionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitListagg_overflow_clause(PlSqlParser.Listagg_overflow_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOther_function(PlSqlParser.Other_functionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOver_clause_keyword(PlSqlParser.Over_clause_keywordContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitWithin_or_over_clause_keyword(PlSqlParser.Within_or_over_clause_keywordContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitStandard_prediction_function_keyword(PlSqlParser.Standard_prediction_function_keywordContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOver_clause(PlSqlParser.Over_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitWindowing_clause(PlSqlParser.Windowing_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitWindowing_type(PlSqlParser.Windowing_typeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitWindowing_elements(PlSqlParser.Windowing_elementsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUsing_clause(PlSqlParser.Using_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUsing_element(PlSqlParser.Using_elementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCollect_order_by_part(PlSqlParser.Collect_order_by_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitWithin_or_over_part(PlSqlParser.Within_or_over_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCost_matrix_clause(PlSqlParser.Cost_matrix_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXml_passing_clause(PlSqlParser.Xml_passing_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXml_attributes_clause(PlSqlParser.Xml_attributes_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXml_namespaces_clause(PlSqlParser.Xml_namespaces_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXml_table_column(PlSqlParser.Xml_table_columnContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXml_general_default_part(PlSqlParser.Xml_general_default_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXml_multiuse_expression_element(PlSqlParser.Xml_multiuse_expression_elementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXmlroot_param_version_part(PlSqlParser.Xmlroot_param_version_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXmlroot_param_standalone_part(PlSqlParser.Xmlroot_param_standalone_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXmlserialize_param_enconding_part(PlSqlParser.Xmlserialize_param_enconding_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXmlserialize_param_version_part(PlSqlParser.Xmlserialize_param_version_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXmlserialize_param_ident_part(PlSqlParser.Xmlserialize_param_ident_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSql_plus_command(PlSqlParser.Sql_plus_commandContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitWhenever_command(PlSqlParser.Whenever_commandContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSet_command(PlSqlParser.Set_commandContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPartition_extension_clause(PlSqlParser.Partition_extension_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitColumn_alias(PlSqlParser.Column_aliasContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTable_alias(PlSqlParser.Table_aliasContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitWhere_clause(PlSqlParser.Where_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitInto_clause(PlSqlParser.Into_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXml_column_name(PlSqlParser.Xml_column_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCost_class_name(PlSqlParser.Cost_class_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAttribute_name(PlSqlParser.Attribute_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSavepoint_name(PlSqlParser.Savepoint_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRollback_segment_name(PlSqlParser.Rollback_segment_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTable_var_name(PlSqlParser.Table_var_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSchema_name(PlSqlParser.Schema_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRoutine_name(PlSqlParser.Routine_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPackage_name(PlSqlParser.Package_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitImplementation_type_name(PlSqlParser.Implementation_type_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitParameter_name(PlSqlParser.Parameter_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitReference_model_name(PlSqlParser.Reference_model_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitMain_model_name(PlSqlParser.Main_model_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitContainer_tableview_name(PlSqlParser.Container_tableview_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitAggregate_function_name(PlSqlParser.Aggregate_function_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitQuery_name(PlSqlParser.Query_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitGrantee_name(PlSqlParser.Grantee_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRole_name(PlSqlParser.Role_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitConstraint_name(PlSqlParser.Constraint_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLabel_name(PlSqlParser.Label_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitType_name(PlSqlParser.Type_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSequence_name(PlSqlParser.Sequence_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitException_name(PlSqlParser.Exception_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFunction_name(PlSqlParser.Function_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitProcedure_name(PlSqlParser.Procedure_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTrigger_name(PlSqlParser.Trigger_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitVariable_name(PlSqlParser.Variable_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIndex_name(PlSqlParser.Index_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCursor_name(PlSqlParser.Cursor_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRecord_name(PlSqlParser.Record_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCollection_name(PlSqlParser.Collection_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitLink_name(PlSqlParser.Link_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitColumn_name(PlSqlParser.Column_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRecycle_bin_tableview_name(PlSqlParser.Recycle_bin_tableview_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTableview_name(PlSqlParser.Tableview_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitXmltable(PlSqlParser.XmltableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitChar_set_name(PlSqlParser.Char_set_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSynonym_name(PlSqlParser.Synonym_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSchema_object_name(PlSqlParser.Schema_object_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDir_object_name(PlSqlParser.Dir_object_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitUser_object_name(PlSqlParser.User_object_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitGrant_object_name(PlSqlParser.Grant_object_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitColumn_list(PlSqlParser.Column_listContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitParen_column_list(PlSqlParser.Paren_column_listContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitKeep_clause(PlSqlParser.Keep_clauseContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFunction_argument(PlSqlParser.Function_argumentContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFunction_argument_analytic(PlSqlParser.Function_argument_analyticContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitFunction_argument_modeling(PlSqlParser.Function_argument_modelingContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRespect_or_ignore_nulls(PlSqlParser.Respect_or_ignore_nullsContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitArgument(PlSqlParser.ArgumentContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitType_spec(PlSqlParser.Type_specContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitDatatype(PlSqlParser.DatatypeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitPrecision_part(PlSqlParser.Precision_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitCharacter_varying(PlSqlParser.Character_varyingContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitChar_varying(PlSqlParser.Char_varyingContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNchar_varying(PlSqlParser.Nchar_varyingContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNational_character_varying(PlSqlParser.National_character_varyingContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNational_character(PlSqlParser.National_characterContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNational_char_varying(PlSqlParser.National_char_varyingContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNational_char(PlSqlParser.National_charContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNative_datatype_element(PlSqlParser.Native_datatype_elementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitBind_variable(PlSqlParser.Bind_variableContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitGeneral_element(PlSqlParser.General_elementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitGeneral_element_part(PlSqlParser.General_element_partContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitTable_element(PlSqlParser.Table_elementContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitObject_privilege(PlSqlParser.Object_privilegeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitSystem_privilege(PlSqlParser.System_privilegeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitConstant(PlSqlParser.ConstantContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNumeric(PlSqlParser.NumericContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNumeric_negative(PlSqlParser.Numeric_negativeContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitQuoted_string(PlSqlParser.Quoted_stringContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitIdentifier(PlSqlParser.IdentifierContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitId_expression(PlSqlParser.Id_expressionContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitOuter_join_sign(PlSqlParser.Outer_join_signContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitRegular_id(PlSqlParser.Regular_idContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNon_reserved_keywords_in_12c(PlSqlParser.Non_reserved_keywords_in_12cContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNon_reserved_keywords_pre12c(PlSqlParser.Non_reserved_keywords_pre12cContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitString_function_name(PlSqlParser.String_function_nameContext ctx) {
      return this.visitChildren(ctx);
   }

   public Object visitNumeric_function_name(PlSqlParser.Numeric_function_nameContext ctx) {
      return this.visitChildren(ctx);
   }
}
