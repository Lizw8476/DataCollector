package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr;

import org.antlr.v4.runtime.tree.ParseTreeVisitor;

public interface PlSqlParserVisitor extends ParseTreeVisitor {
   Object visitSql_script(PlSqlParser.Sql_scriptContext var1);

   Object visitUnit_statement(PlSqlParser.Unit_statementContext var1);

   Object visitDrop_function(PlSqlParser.Drop_functionContext var1);

   Object visitAlter_function(PlSqlParser.Alter_functionContext var1);

   Object visitCreate_function_body(PlSqlParser.Create_function_bodyContext var1);

   Object visitParallel_enable_clause(PlSqlParser.Parallel_enable_clauseContext var1);

   Object visitPartition_by_clause(PlSqlParser.Partition_by_clauseContext var1);

   Object visitResult_cache_clause(PlSqlParser.Result_cache_clauseContext var1);

   Object visitRelies_on_part(PlSqlParser.Relies_on_partContext var1);

   Object visitStreaming_clause(PlSqlParser.Streaming_clauseContext var1);

   Object visitDrop_package(PlSqlParser.Drop_packageContext var1);

   Object visitAlter_package(PlSqlParser.Alter_packageContext var1);

   Object visitCreate_package(PlSqlParser.Create_packageContext var1);

   Object visitCreate_package_body(PlSqlParser.Create_package_bodyContext var1);

   Object visitPackage_obj_spec(PlSqlParser.Package_obj_specContext var1);

   Object visitProcedure_spec(PlSqlParser.Procedure_specContext var1);

   Object visitFunction_spec(PlSqlParser.Function_specContext var1);

   Object visitPackage_obj_body(PlSqlParser.Package_obj_bodyContext var1);

   Object visitDrop_procedure(PlSqlParser.Drop_procedureContext var1);

   Object visitAlter_procedure(PlSqlParser.Alter_procedureContext var1);

   Object visitFunction_body(PlSqlParser.Function_bodyContext var1);

   Object visitProcedure_body(PlSqlParser.Procedure_bodyContext var1);

   Object visitCreate_procedure_body(PlSqlParser.Create_procedure_bodyContext var1);

   Object visitDrop_trigger(PlSqlParser.Drop_triggerContext var1);

   Object visitAlter_trigger(PlSqlParser.Alter_triggerContext var1);

   Object visitCreate_trigger(PlSqlParser.Create_triggerContext var1);

   Object visitTrigger_follows_clause(PlSqlParser.Trigger_follows_clauseContext var1);

   Object visitTrigger_when_clause(PlSqlParser.Trigger_when_clauseContext var1);

   Object visitSimple_dml_trigger(PlSqlParser.Simple_dml_triggerContext var1);

   Object visitFor_each_row(PlSqlParser.For_each_rowContext var1);

   Object visitCompound_dml_trigger(PlSqlParser.Compound_dml_triggerContext var1);

   Object visitNon_dml_trigger(PlSqlParser.Non_dml_triggerContext var1);

   Object visitTrigger_body(PlSqlParser.Trigger_bodyContext var1);

   Object visitRoutine_clause(PlSqlParser.Routine_clauseContext var1);

   Object visitCompound_trigger_block(PlSqlParser.Compound_trigger_blockContext var1);

   Object visitTiming_point_section(PlSqlParser.Timing_point_sectionContext var1);

   Object visitNon_dml_event(PlSqlParser.Non_dml_eventContext var1);

   Object visitDml_event_clause(PlSqlParser.Dml_event_clauseContext var1);

   Object visitDml_event_element(PlSqlParser.Dml_event_elementContext var1);

   Object visitDml_event_nested_clause(PlSqlParser.Dml_event_nested_clauseContext var1);

   Object visitReferencing_clause(PlSqlParser.Referencing_clauseContext var1);

   Object visitReferencing_element(PlSqlParser.Referencing_elementContext var1);

   Object visitDrop_type(PlSqlParser.Drop_typeContext var1);

   Object visitAlter_type(PlSqlParser.Alter_typeContext var1);

   Object visitCompile_type_clause(PlSqlParser.Compile_type_clauseContext var1);

   Object visitReplace_type_clause(PlSqlParser.Replace_type_clauseContext var1);

   Object visitAlter_method_spec(PlSqlParser.Alter_method_specContext var1);

   Object visitAlter_method_element(PlSqlParser.Alter_method_elementContext var1);

   Object visitAlter_attribute_definition(PlSqlParser.Alter_attribute_definitionContext var1);

   Object visitAttribute_definition(PlSqlParser.Attribute_definitionContext var1);

   Object visitAlter_collection_clauses(PlSqlParser.Alter_collection_clausesContext var1);

   Object visitDependent_handling_clause(PlSqlParser.Dependent_handling_clauseContext var1);

   Object visitDependent_exceptions_part(PlSqlParser.Dependent_exceptions_partContext var1);

   Object visitCreate_type(PlSqlParser.Create_typeContext var1);

   Object visitType_definition(PlSqlParser.Type_definitionContext var1);

   Object visitObject_type_def(PlSqlParser.Object_type_defContext var1);

   Object visitObject_as_part(PlSqlParser.Object_as_partContext var1);

   Object visitObject_under_part(PlSqlParser.Object_under_partContext var1);

   Object visitNested_table_type_def(PlSqlParser.Nested_table_type_defContext var1);

   Object visitSqlj_object_type(PlSqlParser.Sqlj_object_typeContext var1);

   Object visitType_body(PlSqlParser.Type_bodyContext var1);

   Object visitType_body_elements(PlSqlParser.Type_body_elementsContext var1);

   Object visitMap_order_func_declaration(PlSqlParser.Map_order_func_declarationContext var1);

   Object visitSubprog_decl_in_type(PlSqlParser.Subprog_decl_in_typeContext var1);

   Object visitProc_decl_in_type(PlSqlParser.Proc_decl_in_typeContext var1);

   Object visitFunc_decl_in_type(PlSqlParser.Func_decl_in_typeContext var1);

   Object visitConstructor_declaration(PlSqlParser.Constructor_declarationContext var1);

   Object visitModifier_clause(PlSqlParser.Modifier_clauseContext var1);

   Object visitObject_member_spec(PlSqlParser.Object_member_specContext var1);

   Object visitSqlj_object_type_attr(PlSqlParser.Sqlj_object_type_attrContext var1);

   Object visitElement_spec(PlSqlParser.Element_specContext var1);

   Object visitElement_spec_options(PlSqlParser.Element_spec_optionsContext var1);

   Object visitSubprogram_spec(PlSqlParser.Subprogram_specContext var1);

   Object visitOverriding_subprogram_spec(PlSqlParser.Overriding_subprogram_specContext var1);

   Object visitOverriding_function_spec(PlSqlParser.Overriding_function_specContext var1);

   Object visitType_procedure_spec(PlSqlParser.Type_procedure_specContext var1);

   Object visitType_function_spec(PlSqlParser.Type_function_specContext var1);

   Object visitConstructor_spec(PlSqlParser.Constructor_specContext var1);

   Object visitMap_order_function_spec(PlSqlParser.Map_order_function_specContext var1);

   Object visitPragma_clause(PlSqlParser.Pragma_clauseContext var1);

   Object visitPragma_elements(PlSqlParser.Pragma_elementsContext var1);

   Object visitType_elements_parameter(PlSqlParser.Type_elements_parameterContext var1);

   Object visitDrop_sequence(PlSqlParser.Drop_sequenceContext var1);

   Object visitAlter_sequence(PlSqlParser.Alter_sequenceContext var1);

   Object visitAlter_session(PlSqlParser.Alter_sessionContext var1);

   Object visitAlter_session_set_clause(PlSqlParser.Alter_session_set_clauseContext var1);

   Object visitCreate_sequence(PlSqlParser.Create_sequenceContext var1);

   Object visitSequence_spec(PlSqlParser.Sequence_specContext var1);

   Object visitSequence_start_clause(PlSqlParser.Sequence_start_clauseContext var1);

   Object visitCreate_index(PlSqlParser.Create_indexContext var1);

   Object visitCluster_index_clause(PlSqlParser.Cluster_index_clauseContext var1);

   Object visitCluster_name(PlSqlParser.Cluster_nameContext var1);

   Object visitTable_index_clause(PlSqlParser.Table_index_clauseContext var1);

   Object visitBitmap_join_index_clause(PlSqlParser.Bitmap_join_index_clauseContext var1);

   Object visitIndex_expr(PlSqlParser.Index_exprContext var1);

   Object visitIndex_properties(PlSqlParser.Index_propertiesContext var1);

   Object visitDomain_index_clause(PlSqlParser.Domain_index_clauseContext var1);

   Object visitLocal_domain_index_clause(PlSqlParser.Local_domain_index_clauseContext var1);

   Object visitXmlindex_clause(PlSqlParser.Xmlindex_clauseContext var1);

   Object visitLocal_xmlindex_clause(PlSqlParser.Local_xmlindex_clauseContext var1);

   Object visitGlobal_partitioned_index(PlSqlParser.Global_partitioned_indexContext var1);

   Object visitIndex_partitioning_clause(PlSqlParser.Index_partitioning_clauseContext var1);

   Object visitLocal_partitioned_index(PlSqlParser.Local_partitioned_indexContext var1);

   Object visitOn_range_partitioned_table(PlSqlParser.On_range_partitioned_tableContext var1);

   Object visitOn_list_partitioned_table(PlSqlParser.On_list_partitioned_tableContext var1);

   Object visitPartitioned_table(PlSqlParser.Partitioned_tableContext var1);

   Object visitOn_hash_partitioned_table(PlSqlParser.On_hash_partitioned_tableContext var1);

   Object visitOn_hash_partitioned_clause(PlSqlParser.On_hash_partitioned_clauseContext var1);

   Object visitOn_comp_partitioned_table(PlSqlParser.On_comp_partitioned_tableContext var1);

   Object visitOn_comp_partitioned_clause(PlSqlParser.On_comp_partitioned_clauseContext var1);

   Object visitIndex_subpartition_clause(PlSqlParser.Index_subpartition_clauseContext var1);

   Object visitIndex_subpartition_subclause(PlSqlParser.Index_subpartition_subclauseContext var1);

   Object visitOdci_parameters(PlSqlParser.Odci_parametersContext var1);

   Object visitIndextype(PlSqlParser.IndextypeContext var1);

   Object visitAlter_index(PlSqlParser.Alter_indexContext var1);

   Object visitAlter_index_ops_set1(PlSqlParser.Alter_index_ops_set1Context var1);

   Object visitAlter_index_ops_set2(PlSqlParser.Alter_index_ops_set2Context var1);

   Object visitVisible_or_invisible(PlSqlParser.Visible_or_invisibleContext var1);

   Object visitMonitoring_nomonitoring(PlSqlParser.Monitoring_nomonitoringContext var1);

   Object visitRebuild_clause(PlSqlParser.Rebuild_clauseContext var1);

   Object visitAlter_index_partitioning(PlSqlParser.Alter_index_partitioningContext var1);

   Object visitModify_index_default_attrs(PlSqlParser.Modify_index_default_attrsContext var1);

   Object visitAdd_hash_index_partition(PlSqlParser.Add_hash_index_partitionContext var1);

   Object visitCoalesce_index_partition(PlSqlParser.Coalesce_index_partitionContext var1);

   Object visitModify_index_partition(PlSqlParser.Modify_index_partitionContext var1);

   Object visitModify_index_partitions_ops(PlSqlParser.Modify_index_partitions_opsContext var1);

   Object visitRename_index_partition(PlSqlParser.Rename_index_partitionContext var1);

   Object visitDrop_index_partition(PlSqlParser.Drop_index_partitionContext var1);

   Object visitSplit_index_partition(PlSqlParser.Split_index_partitionContext var1);

   Object visitIndex_partition_description(PlSqlParser.Index_partition_descriptionContext var1);

   Object visitModify_index_subpartition(PlSqlParser.Modify_index_subpartitionContext var1);

   Object visitPartition_name_old(PlSqlParser.Partition_name_oldContext var1);

   Object visitNew_partition_name(PlSqlParser.New_partition_nameContext var1);

   Object visitNew_index_name(PlSqlParser.New_index_nameContext var1);

   Object visitCreate_user(PlSqlParser.Create_userContext var1);

   Object visitAlter_user(PlSqlParser.Alter_userContext var1);

   Object visitAlter_identified_by(PlSqlParser.Alter_identified_byContext var1);

   Object visitIdentified_by(PlSqlParser.Identified_byContext var1);

   Object visitIdentified_other_clause(PlSqlParser.Identified_other_clauseContext var1);

   Object visitUser_tablespace_clause(PlSqlParser.User_tablespace_clauseContext var1);

   Object visitQuota_clause(PlSqlParser.Quota_clauseContext var1);

   Object visitProfile_clause(PlSqlParser.Profile_clauseContext var1);

   Object visitRole_clause(PlSqlParser.Role_clauseContext var1);

   Object visitUser_default_role_clause(PlSqlParser.User_default_role_clauseContext var1);

   Object visitPassword_expire_clause(PlSqlParser.Password_expire_clauseContext var1);

   Object visitUser_lock_clause(PlSqlParser.User_lock_clauseContext var1);

   Object visitUser_editions_clause(PlSqlParser.User_editions_clauseContext var1);

   Object visitAlter_user_editions_clause(PlSqlParser.Alter_user_editions_clauseContext var1);

   Object visitProxy_clause(PlSqlParser.Proxy_clauseContext var1);

   Object visitContainer_names(PlSqlParser.Container_namesContext var1);

   Object visitSet_container_data(PlSqlParser.Set_container_dataContext var1);

   Object visitAdd_rem_container_data(PlSqlParser.Add_rem_container_dataContext var1);

   Object visitContainer_data_clause(PlSqlParser.Container_data_clauseContext var1);

   Object visitAnalyze(PlSqlParser.AnalyzeContext var1);

   Object visitPartition_extention_clause(PlSqlParser.Partition_extention_clauseContext var1);

   Object visitValidation_clauses(PlSqlParser.Validation_clausesContext var1);

   Object visitCompute_clauses(PlSqlParser.Compute_clausesContext var1);

   Object visitFor_clause(PlSqlParser.For_clauseContext var1);

   Object visitOnline_or_offline(PlSqlParser.Online_or_offlineContext var1);

   Object visitInto_clause1(PlSqlParser.Into_clause1Context var1);

   Object visitPartition_key_value(PlSqlParser.Partition_key_valueContext var1);

   Object visitSubpartition_key_value(PlSqlParser.Subpartition_key_valueContext var1);

   Object visitAssociate_statistics(PlSqlParser.Associate_statisticsContext var1);

   Object visitColumn_association(PlSqlParser.Column_associationContext var1);

   Object visitFunction_association(PlSqlParser.Function_associationContext var1);

   Object visitIndextype_name(PlSqlParser.Indextype_nameContext var1);

   Object visitUsing_statistics_type(PlSqlParser.Using_statistics_typeContext var1);

   Object visitStatistics_type_name(PlSqlParser.Statistics_type_nameContext var1);

   Object visitDefault_cost_clause(PlSqlParser.Default_cost_clauseContext var1);

   Object visitCpu_cost(PlSqlParser.Cpu_costContext var1);

   Object visitIo_cost(PlSqlParser.Io_costContext var1);

   Object visitNetwork_cost(PlSqlParser.Network_costContext var1);

   Object visitDefault_selectivity_clause(PlSqlParser.Default_selectivity_clauseContext var1);

   Object visitDefault_selectivity(PlSqlParser.Default_selectivityContext var1);

   Object visitStorage_table_clause(PlSqlParser.Storage_table_clauseContext var1);

   Object visitUnified_auditing(PlSqlParser.Unified_auditingContext var1);

   Object visitPolicy_name(PlSqlParser.Policy_nameContext var1);

   Object visitAudit_traditional(PlSqlParser.Audit_traditionalContext var1);

   Object visitAudit_direct_path(PlSqlParser.Audit_direct_pathContext var1);

   Object visitAudit_container_clause(PlSqlParser.Audit_container_clauseContext var1);

   Object visitAudit_operation_clause(PlSqlParser.Audit_operation_clauseContext var1);

   Object visitAuditing_by_clause(PlSqlParser.Auditing_by_clauseContext var1);

   Object visitAudit_user(PlSqlParser.Audit_userContext var1);

   Object visitAudit_schema_object_clause(PlSqlParser.Audit_schema_object_clauseContext var1);

   Object visitSql_operation(PlSqlParser.Sql_operationContext var1);

   Object visitAuditing_on_clause(PlSqlParser.Auditing_on_clauseContext var1);

   Object visitModel_name(PlSqlParser.Model_nameContext var1);

   Object visitObject_name(PlSqlParser.Object_nameContext var1);

   Object visitProfile_name(PlSqlParser.Profile_nameContext var1);

   Object visitSql_statement_shortcut(PlSqlParser.Sql_statement_shortcutContext var1);

   Object visitDrop_index(PlSqlParser.Drop_indexContext var1);

   Object visitRename_object(PlSqlParser.Rename_objectContext var1);

   Object visitGrant_statement(PlSqlParser.Grant_statementContext var1);

   Object visitContainer_clause(PlSqlParser.Container_clauseContext var1);

   Object visitCreate_directory(PlSqlParser.Create_directoryContext var1);

   Object visitDirectory_name(PlSqlParser.Directory_nameContext var1);

   Object visitDirectory_path(PlSqlParser.Directory_pathContext var1);

   Object visitAlter_library(PlSqlParser.Alter_libraryContext var1);

   Object visitLibrary_editionable(PlSqlParser.Library_editionableContext var1);

   Object visitLibrary_debug(PlSqlParser.Library_debugContext var1);

   Object visitCompiler_parameters_clause(PlSqlParser.Compiler_parameters_clauseContext var1);

   Object visitParameter_value(PlSqlParser.Parameter_valueContext var1);

   Object visitLibrary_name(PlSqlParser.Library_nameContext var1);

   Object visitAlter_view(PlSqlParser.Alter_viewContext var1);

   Object visitAlter_view_editionable(PlSqlParser.Alter_view_editionableContext var1);

   Object visitCreate_view(PlSqlParser.Create_viewContext var1);

   Object visitView_options(PlSqlParser.View_optionsContext var1);

   Object visitView_alias_constraint(PlSqlParser.View_alias_constraintContext var1);

   Object visitObject_view_clause(PlSqlParser.Object_view_clauseContext var1);

   Object visitInline_constraint(PlSqlParser.Inline_constraintContext var1);

   Object visitInline_ref_constraint(PlSqlParser.Inline_ref_constraintContext var1);

   Object visitOut_of_line_ref_constraint(PlSqlParser.Out_of_line_ref_constraintContext var1);

   Object visitOut_of_line_constraint(PlSqlParser.Out_of_line_constraintContext var1);

   Object visitConstraint_state(PlSqlParser.Constraint_stateContext var1);

   Object visitAlter_tablespace(PlSqlParser.Alter_tablespaceContext var1);

   Object visitDatafile_tempfile_clauses(PlSqlParser.Datafile_tempfile_clausesContext var1);

   Object visitTablespace_logging_clauses(PlSqlParser.Tablespace_logging_clausesContext var1);

   Object visitTablespace_group_clause(PlSqlParser.Tablespace_group_clauseContext var1);

   Object visitTablespace_group_name(PlSqlParser.Tablespace_group_nameContext var1);

   Object visitTablespace_state_clauses(PlSqlParser.Tablespace_state_clausesContext var1);

   Object visitFlashback_mode_clause(PlSqlParser.Flashback_mode_clauseContext var1);

   Object visitNew_tablespace_name(PlSqlParser.New_tablespace_nameContext var1);

   Object visitCreate_tablespace(PlSqlParser.Create_tablespaceContext var1);

   Object visitPermanent_tablespace_clause(PlSqlParser.Permanent_tablespace_clauseContext var1);

   Object visitTablespace_encryption_spec(PlSqlParser.Tablespace_encryption_specContext var1);

   Object visitLogging_clause(PlSqlParser.Logging_clauseContext var1);

   Object visitExtent_management_clause(PlSqlParser.Extent_management_clauseContext var1);

   Object visitSegment_management_clause(PlSqlParser.Segment_management_clauseContext var1);

   Object visitTemporary_tablespace_clause(PlSqlParser.Temporary_tablespace_clauseContext var1);

   Object visitUndo_tablespace_clause(PlSqlParser.Undo_tablespace_clauseContext var1);

   Object visitTablespace_retention_clause(PlSqlParser.Tablespace_retention_clauseContext var1);

   Object visitDatafile_specification(PlSqlParser.Datafile_specificationContext var1);

   Object visitTempfile_specification(PlSqlParser.Tempfile_specificationContext var1);

   Object visitDatafile_tempfile_spec(PlSqlParser.Datafile_tempfile_specContext var1);

   Object visitRedo_log_file_spec(PlSqlParser.Redo_log_file_specContext var1);

   Object visitAutoextend_clause(PlSqlParser.Autoextend_clauseContext var1);

   Object visitMaxsize_clause(PlSqlParser.Maxsize_clauseContext var1);

   Object visitBuild_clause(PlSqlParser.Build_clauseContext var1);

   Object visitParallel_clause(PlSqlParser.Parallel_clauseContext var1);

   Object visitAlter_materialized_view(PlSqlParser.Alter_materialized_viewContext var1);

   Object visitAlter_mv_option1(PlSqlParser.Alter_mv_option1Context var1);

   Object visitAlter_mv_refresh(PlSqlParser.Alter_mv_refreshContext var1);

   Object visitRollback_segment(PlSqlParser.Rollback_segmentContext var1);

   Object visitModify_mv_column_clause(PlSqlParser.Modify_mv_column_clauseContext var1);

   Object visitAlter_materialized_view_log(PlSqlParser.Alter_materialized_view_logContext var1);

   Object visitAdd_mv_log_column_clause(PlSqlParser.Add_mv_log_column_clauseContext var1);

   Object visitMove_mv_log_clause(PlSqlParser.Move_mv_log_clauseContext var1);

   Object visitMv_log_augmentation(PlSqlParser.Mv_log_augmentationContext var1);

   Object visitDatetime_expr(PlSqlParser.Datetime_exprContext var1);

   Object visitInterval_expr(PlSqlParser.Interval_exprContext var1);

   Object visitSynchronous_or_asynchronous(PlSqlParser.Synchronous_or_asynchronousContext var1);

   Object visitIncluding_or_excluding(PlSqlParser.Including_or_excludingContext var1);

   Object visitCreate_materialized_view_log(PlSqlParser.Create_materialized_view_logContext var1);

   Object visitNew_values_clause(PlSqlParser.New_values_clauseContext var1);

   Object visitMv_log_purge_clause(PlSqlParser.Mv_log_purge_clauseContext var1);

   Object visitCreate_materialized_view(PlSqlParser.Create_materialized_viewContext var1);

   Object visitCreate_mv_refresh(PlSqlParser.Create_mv_refreshContext var1);

   Object visitCreate_context(PlSqlParser.Create_contextContext var1);

   Object visitOracle_namespace(PlSqlParser.Oracle_namespaceContext var1);

   Object visitCreate_cluster(PlSqlParser.Create_clusterContext var1);

   Object visitCreate_table(PlSqlParser.Create_tableContext var1);

   Object visitXmltype_table(PlSqlParser.Xmltype_tableContext var1);

   Object visitXmltype_virtual_columns(PlSqlParser.Xmltype_virtual_columnsContext var1);

   Object visitXmltype_column_properties(PlSqlParser.Xmltype_column_propertiesContext var1);

   Object visitXmltype_storage(PlSqlParser.Xmltype_storageContext var1);

   Object visitXmlschema_spec(PlSqlParser.Xmlschema_specContext var1);

   Object visitObject_table(PlSqlParser.Object_tableContext var1);

   Object visitOid_index_clause(PlSqlParser.Oid_index_clauseContext var1);

   Object visitOid_clause(PlSqlParser.Oid_clauseContext var1);

   Object visitObject_properties(PlSqlParser.Object_propertiesContext var1);

   Object visitObject_table_substitution(PlSqlParser.Object_table_substitutionContext var1);

   Object visitRelational_table(PlSqlParser.Relational_tableContext var1);

   Object visitRelational_property(PlSqlParser.Relational_propertyContext var1);

   Object visitTable_partitioning_clauses(PlSqlParser.Table_partitioning_clausesContext var1);

   Object visitRange_partitions(PlSqlParser.Range_partitionsContext var1);

   Object visitList_partitions(PlSqlParser.List_partitionsContext var1);

   Object visitHash_partitions(PlSqlParser.Hash_partitionsContext var1);

   Object visitIndividual_hash_partitions(PlSqlParser.Individual_hash_partitionsContext var1);

   Object visitHash_partitions_by_quantity(PlSqlParser.Hash_partitions_by_quantityContext var1);

   Object visitHash_partition_quantity(PlSqlParser.Hash_partition_quantityContext var1);

   Object visitComposite_range_partitions(PlSqlParser.Composite_range_partitionsContext var1);

   Object visitComposite_list_partitions(PlSqlParser.Composite_list_partitionsContext var1);

   Object visitComposite_hash_partitions(PlSqlParser.Composite_hash_partitionsContext var1);

   Object visitReference_partitioning(PlSqlParser.Reference_partitioningContext var1);

   Object visitReference_partition_desc(PlSqlParser.Reference_partition_descContext var1);

   Object visitSystem_partitioning(PlSqlParser.System_partitioningContext var1);

   Object visitRange_partition_desc(PlSqlParser.Range_partition_descContext var1);

   Object visitList_partition_desc(PlSqlParser.List_partition_descContext var1);

   Object visitSubpartition_template(PlSqlParser.Subpartition_templateContext var1);

   Object visitHash_subpartition_quantity(PlSqlParser.Hash_subpartition_quantityContext var1);

   Object visitSubpartition_by_range(PlSqlParser.Subpartition_by_rangeContext var1);

   Object visitSubpartition_by_list(PlSqlParser.Subpartition_by_listContext var1);

   Object visitSubpartition_by_hash(PlSqlParser.Subpartition_by_hashContext var1);

   Object visitSubpartition_name(PlSqlParser.Subpartition_nameContext var1);

   Object visitRange_subpartition_desc(PlSqlParser.Range_subpartition_descContext var1);

   Object visitList_subpartition_desc(PlSqlParser.List_subpartition_descContext var1);

   Object visitIndividual_hash_subparts(PlSqlParser.Individual_hash_subpartsContext var1);

   Object visitHash_subparts_by_quantity(PlSqlParser.Hash_subparts_by_quantityContext var1);

   Object visitRange_values_clause(PlSqlParser.Range_values_clauseContext var1);

   Object visitList_values_clause(PlSqlParser.List_values_clauseContext var1);

   Object visitTable_partition_description(PlSqlParser.Table_partition_descriptionContext var1);

   Object visitPartitioning_storage_clause(PlSqlParser.Partitioning_storage_clauseContext var1);

   Object visitLob_partitioning_storage(PlSqlParser.Lob_partitioning_storageContext var1);

   Object visitDatatype_null_enable(PlSqlParser.Datatype_null_enableContext var1);

   Object visitSize_clause(PlSqlParser.Size_clauseContext var1);

   Object visitTable_compression(PlSqlParser.Table_compressionContext var1);

   Object visitPhysical_attributes_clause(PlSqlParser.Physical_attributes_clauseContext var1);

   Object visitStorage_clause(PlSqlParser.Storage_clauseContext var1);

   Object visitDeferred_segment_creation(PlSqlParser.Deferred_segment_creationContext var1);

   Object visitSegment_attributes_clause(PlSqlParser.Segment_attributes_clauseContext var1);

   Object visitPhysical_properties(PlSqlParser.Physical_propertiesContext var1);

   Object visitOrganization(PlSqlParser.OrganizationContext var1);

   Object visitString_to_discard(PlSqlParser.String_to_discardContext var1);

   Object visitRow_movement_clause(PlSqlParser.Row_movement_clauseContext var1);

   Object visitFlashback_archive_clause(PlSqlParser.Flashback_archive_clauseContext var1);

   Object visitLog_grp(PlSqlParser.Log_grpContext var1);

   Object visitSupplemental_table_logging(PlSqlParser.Supplemental_table_loggingContext var1);

   Object visitSupplemental_log_grp_clause(PlSqlParser.Supplemental_log_grp_clauseContext var1);

   Object visitSupplemental_id_key_clause(PlSqlParser.Supplemental_id_key_clauseContext var1);

   Object visitAllocate_extent_clause(PlSqlParser.Allocate_extent_clauseContext var1);

   Object visitDeallocate_unused_clause(PlSqlParser.Deallocate_unused_clauseContext var1);

   Object visitShrink_clause(PlSqlParser.Shrink_clauseContext var1);

   Object visitRecords_per_block_clause(PlSqlParser.Records_per_block_clauseContext var1);

   Object visitUpgrade_table_clause(PlSqlParser.Upgrade_table_clauseContext var1);

   Object visitTruncate_table(PlSqlParser.Truncate_tableContext var1);

   Object visitDrop_table(PlSqlParser.Drop_tableContext var1);

   Object visitDrop_view(PlSqlParser.Drop_viewContext var1);

   Object visitComment_on_column(PlSqlParser.Comment_on_columnContext var1);

   Object visitEnable_or_disable(PlSqlParser.Enable_or_disableContext var1);

   Object visitAllow_or_disallow(PlSqlParser.Allow_or_disallowContext var1);

   Object visitCreate_synonym(PlSqlParser.Create_synonymContext var1);

   Object visitComment_on_table(PlSqlParser.Comment_on_tableContext var1);

   Object visitComment_on_materialized(PlSqlParser.Comment_on_materializedContext var1);

   Object visitAlter_cluster(PlSqlParser.Alter_clusterContext var1);

   Object visitCache_or_nocache(PlSqlParser.Cache_or_nocacheContext var1);

   Object visitDatabase_name(PlSqlParser.Database_nameContext var1);

   Object visitAlter_database(PlSqlParser.Alter_databaseContext var1);

   Object visitStartup_clauses(PlSqlParser.Startup_clausesContext var1);

   Object visitResetlogs_or_noresetlogs(PlSqlParser.Resetlogs_or_noresetlogsContext var1);

   Object visitUpgrade_or_downgrade(PlSqlParser.Upgrade_or_downgradeContext var1);

   Object visitRecovery_clauses(PlSqlParser.Recovery_clausesContext var1);

   Object visitBegin_or_end(PlSqlParser.Begin_or_endContext var1);

   Object visitGeneral_recovery(PlSqlParser.General_recoveryContext var1);

   Object visitFull_database_recovery(PlSqlParser.Full_database_recoveryContext var1);

   Object visitPartial_database_recovery(PlSqlParser.Partial_database_recoveryContext var1);

   Object visitPartial_database_recovery_10g(PlSqlParser.Partial_database_recovery_10gContext var1);

   Object visitManaged_standby_recovery(PlSqlParser.Managed_standby_recoveryContext var1);

   Object visitDb_name(PlSqlParser.Db_nameContext var1);

   Object visitDatabase_file_clauses(PlSqlParser.Database_file_clausesContext var1);

   Object visitCreate_datafile_clause(PlSqlParser.Create_datafile_clauseContext var1);

   Object visitAlter_datafile_clause(PlSqlParser.Alter_datafile_clauseContext var1);

   Object visitAlter_tempfile_clause(PlSqlParser.Alter_tempfile_clauseContext var1);

   Object visitLogfile_clauses(PlSqlParser.Logfile_clausesContext var1);

   Object visitAdd_logfile_clauses(PlSqlParser.Add_logfile_clausesContext var1);

   Object visitLog_file_group(PlSqlParser.Log_file_groupContext var1);

   Object visitDrop_logfile_clauses(PlSqlParser.Drop_logfile_clausesContext var1);

   Object visitSwitch_logfile_clause(PlSqlParser.Switch_logfile_clauseContext var1);

   Object visitSupplemental_db_logging(PlSqlParser.Supplemental_db_loggingContext var1);

   Object visitAdd_or_drop(PlSqlParser.Add_or_dropContext var1);

   Object visitSupplemental_plsql_clause(PlSqlParser.Supplemental_plsql_clauseContext var1);

   Object visitLogfile_descriptor(PlSqlParser.Logfile_descriptorContext var1);

   Object visitControlfile_clauses(PlSqlParser.Controlfile_clausesContext var1);

   Object visitTrace_file_clause(PlSqlParser.Trace_file_clauseContext var1);

   Object visitStandby_database_clauses(PlSqlParser.Standby_database_clausesContext var1);

   Object visitActivate_standby_db_clause(PlSqlParser.Activate_standby_db_clauseContext var1);

   Object visitMaximize_standby_db_clause(PlSqlParser.Maximize_standby_db_clauseContext var1);

   Object visitRegister_logfile_clause(PlSqlParser.Register_logfile_clauseContext var1);

   Object visitCommit_switchover_clause(PlSqlParser.Commit_switchover_clauseContext var1);

   Object visitStart_standby_clause(PlSqlParser.Start_standby_clauseContext var1);

   Object visitStop_standby_clause(PlSqlParser.Stop_standby_clauseContext var1);

   Object visitConvert_database_clause(PlSqlParser.Convert_database_clauseContext var1);

   Object visitDefault_settings_clause(PlSqlParser.Default_settings_clauseContext var1);

   Object visitSet_time_zone_clause(PlSqlParser.Set_time_zone_clauseContext var1);

   Object visitInstance_clauses(PlSqlParser.Instance_clausesContext var1);

   Object visitSecurity_clause(PlSqlParser.Security_clauseContext var1);

   Object visitDomain(PlSqlParser.DomainContext var1);

   Object visitDatabase(PlSqlParser.DatabaseContext var1);

   Object visitEdition_name(PlSqlParser.Edition_nameContext var1);

   Object visitFilenumber(PlSqlParser.FilenumberContext var1);

   Object visitFilename(PlSqlParser.FilenameContext var1);

   Object visitAlter_table(PlSqlParser.Alter_tableContext var1);

   Object visitAlter_table_properties(PlSqlParser.Alter_table_propertiesContext var1);

   Object visitAlter_table_partitioning(PlSqlParser.Alter_table_partitioningContext var1);

   Object visitAdd_table_partition(PlSqlParser.Add_table_partitionContext var1);

   Object visitDrop_table_partition(PlSqlParser.Drop_table_partitionContext var1);

   Object visitMerge_table_partition(PlSqlParser.Merge_table_partitionContext var1);

   Object visitModify_table_partition(PlSqlParser.Modify_table_partitionContext var1);

   Object visitSplit_table_partition(PlSqlParser.Split_table_partitionContext var1);

   Object visitTruncate_table_partition(PlSqlParser.Truncate_table_partitionContext var1);

   Object visitExchange_table_partition(PlSqlParser.Exchange_table_partitionContext var1);

   Object visitCoalesce_table_partition(PlSqlParser.Coalesce_table_partitionContext var1);

   Object visitAlter_interval_partition(PlSqlParser.Alter_interval_partitionContext var1);

   Object visitPartition_extended_names(PlSqlParser.Partition_extended_namesContext var1);

   Object visitSubpartition_extended_names(PlSqlParser.Subpartition_extended_namesContext var1);

   Object visitAlter_table_properties_1(PlSqlParser.Alter_table_properties_1Context var1);

   Object visitAlter_iot_clauses(PlSqlParser.Alter_iot_clausesContext var1);

   Object visitAlter_mapping_table_clause(PlSqlParser.Alter_mapping_table_clauseContext var1);

   Object visitAlter_overflow_clause(PlSqlParser.Alter_overflow_clauseContext var1);

   Object visitAdd_overflow_clause(PlSqlParser.Add_overflow_clauseContext var1);

   Object visitUpdate_index_clauses(PlSqlParser.Update_index_clausesContext var1);

   Object visitUpdate_global_index_clause(PlSqlParser.Update_global_index_clauseContext var1);

   Object visitUpdate_all_indexes_clause(PlSqlParser.Update_all_indexes_clauseContext var1);

   Object visitUpdate_all_indexes_index_clause(PlSqlParser.Update_all_indexes_index_clauseContext var1);

   Object visitUpdate_index_partition(PlSqlParser.Update_index_partitionContext var1);

   Object visitUpdate_index_subpartition(PlSqlParser.Update_index_subpartitionContext var1);

   Object visitEnable_disable_clause(PlSqlParser.Enable_disable_clauseContext var1);

   Object visitUsing_index_clause(PlSqlParser.Using_index_clauseContext var1);

   Object visitIndex_attributes(PlSqlParser.Index_attributesContext var1);

   Object visitSort_or_nosort(PlSqlParser.Sort_or_nosortContext var1);

   Object visitExceptions_clause(PlSqlParser.Exceptions_clauseContext var1);

   Object visitAlter_external_table(PlSqlParser.Alter_external_tableContext var1);

   Object visitMove_table_clause(PlSqlParser.Move_table_clauseContext var1);

   Object visitIndex_org_table_clause(PlSqlParser.Index_org_table_clauseContext var1);

   Object visitMapping_table_clause(PlSqlParser.Mapping_table_clauseContext var1);

   Object visitKey_compression(PlSqlParser.Key_compressionContext var1);

   Object visitIndex_org_overflow_clause(PlSqlParser.Index_org_overflow_clauseContext var1);

   Object visitColumn_clauses(PlSqlParser.Column_clausesContext var1);

   Object visitModify_collection_retrieval(PlSqlParser.Modify_collection_retrievalContext var1);

   Object visitCollection_item(PlSqlParser.Collection_itemContext var1);

   Object visitRename_column_clause(PlSqlParser.Rename_column_clauseContext var1);

   Object visitOld_column_name(PlSqlParser.Old_column_nameContext var1);

   Object visitNew_column_name(PlSqlParser.New_column_nameContext var1);

   Object visitAdd_modify_drop_column_clauses(PlSqlParser.Add_modify_drop_column_clausesContext var1);

   Object visitDrop_column_clause(PlSqlParser.Drop_column_clauseContext var1);

   Object visitModify_column_clauses(PlSqlParser.Modify_column_clausesContext var1);

   Object visitModify_col_properties(PlSqlParser.Modify_col_propertiesContext var1);

   Object visitModify_col_substitutable(PlSqlParser.Modify_col_substitutableContext var1);

   Object visitAdd_column_clause(PlSqlParser.Add_column_clauseContext var1);

   Object visitAlter_varray_col_properties(PlSqlParser.Alter_varray_col_propertiesContext var1);

   Object visitVarray_col_properties(PlSqlParser.Varray_col_propertiesContext var1);

   Object visitVarray_storage_clause(PlSqlParser.Varray_storage_clauseContext var1);

   Object visitLob_segname(PlSqlParser.Lob_segnameContext var1);

   Object visitLob_item(PlSqlParser.Lob_itemContext var1);

   Object visitLob_storage_parameters(PlSqlParser.Lob_storage_parametersContext var1);

   Object visitLob_storage_clause(PlSqlParser.Lob_storage_clauseContext var1);

   Object visitModify_lob_storage_clause(PlSqlParser.Modify_lob_storage_clauseContext var1);

   Object visitModify_lob_parameters(PlSqlParser.Modify_lob_parametersContext var1);

   Object visitLob_parameters(PlSqlParser.Lob_parametersContext var1);

   Object visitLob_deduplicate_clause(PlSqlParser.Lob_deduplicate_clauseContext var1);

   Object visitLob_compression_clause(PlSqlParser.Lob_compression_clauseContext var1);

   Object visitLob_retention_clause(PlSqlParser.Lob_retention_clauseContext var1);

   Object visitEncryption_spec(PlSqlParser.Encryption_specContext var1);

   Object visitTablespace(PlSqlParser.TablespaceContext var1);

   Object visitVarray_item(PlSqlParser.Varray_itemContext var1);

   Object visitColumn_properties(PlSqlParser.Column_propertiesContext var1);

   Object visitPeriod_definition(PlSqlParser.Period_definitionContext var1);

   Object visitStart_time_column(PlSqlParser.Start_time_columnContext var1);

   Object visitEnd_time_column(PlSqlParser.End_time_columnContext var1);

   Object visitColumn_definition(PlSqlParser.Column_definitionContext var1);

   Object visitVirtual_column_definition(PlSqlParser.Virtual_column_definitionContext var1);

   Object visitVirtual_statistics_column_definition(PlSqlParser.Virtual_statistics_column_definitionContext var1);

   Object visitAutogenerated_sequence_definition(PlSqlParser.Autogenerated_sequence_definitionContext var1);

   Object visitOut_of_line_part_storage(PlSqlParser.Out_of_line_part_storageContext var1);

   Object visitNested_table_col_properties(PlSqlParser.Nested_table_col_propertiesContext var1);

   Object visitNested_item(PlSqlParser.Nested_itemContext var1);

   Object visitSubstitutable_column_clause(PlSqlParser.Substitutable_column_clauseContext var1);

   Object visitPartition_name(PlSqlParser.Partition_nameContext var1);

   Object visitSupplemental_logging_props(PlSqlParser.Supplemental_logging_propsContext var1);

   Object visitColumn_or_attribute(PlSqlParser.Column_or_attributeContext var1);

   Object visitObject_type_col_properties(PlSqlParser.Object_type_col_propertiesContext var1);

   Object visitConstraint_clauses(PlSqlParser.Constraint_clausesContext var1);

   Object visitOld_constraint_name(PlSqlParser.Old_constraint_nameContext var1);

   Object visitNew_constraint_name(PlSqlParser.New_constraint_nameContext var1);

   Object visitDrop_constraint_clause(PlSqlParser.Drop_constraint_clauseContext var1);

   Object visitDrop_primary_key_or_unique_or_generic_clause(PlSqlParser.Drop_primary_key_or_unique_or_generic_clauseContext var1);

   Object visitAdd_constraint(PlSqlParser.Add_constraintContext var1);

   Object visitAdd_constraint_clause(PlSqlParser.Add_constraint_clauseContext var1);

   Object visitCheck_constraint(PlSqlParser.Check_constraintContext var1);

   Object visitDrop_constraint(PlSqlParser.Drop_constraintContext var1);

   Object visitEnable_constraint(PlSqlParser.Enable_constraintContext var1);

   Object visitDisable_constraint(PlSqlParser.Disable_constraintContext var1);

   Object visitForeign_key_clause(PlSqlParser.Foreign_key_clauseContext var1);

   Object visitReferences_clause(PlSqlParser.References_clauseContext var1);

   Object visitOn_delete_clause(PlSqlParser.On_delete_clauseContext var1);

   Object visitUnique_key_clause(PlSqlParser.Unique_key_clauseContext var1);

   Object visitPrimary_key_clause(PlSqlParser.Primary_key_clauseContext var1);

   Object visitAnonymous_block(PlSqlParser.Anonymous_blockContext var1);

   Object visitInvoker_rights_clause(PlSqlParser.Invoker_rights_clauseContext var1);

   Object visitCall_spec(PlSqlParser.Call_specContext var1);

   Object visitJava_spec(PlSqlParser.Java_specContext var1);

   Object visitC_spec(PlSqlParser.C_specContext var1);

   Object visitC_agent_in_clause(PlSqlParser.C_agent_in_clauseContext var1);

   Object visitC_parameters_clause(PlSqlParser.C_parameters_clauseContext var1);

   Object visitParameter(PlSqlParser.ParameterContext var1);

   Object visitDefault_value_part(PlSqlParser.Default_value_partContext var1);

   Object visitSeq_of_declare_specs(PlSqlParser.Seq_of_declare_specsContext var1);

   Object visitDeclare_spec(PlSqlParser.Declare_specContext var1);

   Object visitVariable_declaration(PlSqlParser.Variable_declarationContext var1);

   Object visitSubtype_declaration(PlSqlParser.Subtype_declarationContext var1);

   Object visitCursor_declaration(PlSqlParser.Cursor_declarationContext var1);

   Object visitParameter_spec(PlSqlParser.Parameter_specContext var1);

   Object visitException_declaration(PlSqlParser.Exception_declarationContext var1);

   Object visitPragma_declaration(PlSqlParser.Pragma_declarationContext var1);

   Object visitRecord_type_def(PlSqlParser.Record_type_defContext var1);

   Object visitField_spec(PlSqlParser.Field_specContext var1);

   Object visitRef_cursor_type_def(PlSqlParser.Ref_cursor_type_defContext var1);

   Object visitType_declaration(PlSqlParser.Type_declarationContext var1);

   Object visitTable_type_def(PlSqlParser.Table_type_defContext var1);

   Object visitTable_indexed_by_part(PlSqlParser.Table_indexed_by_partContext var1);

   Object visitVarray_type_def(PlSqlParser.Varray_type_defContext var1);

   Object visitSeq_of_statements(PlSqlParser.Seq_of_statementsContext var1);

   Object visitLabel_declaration(PlSqlParser.Label_declarationContext var1);

   Object visitStatement(PlSqlParser.StatementContext var1);

   Object visitSwallow_to_semi(PlSqlParser.Swallow_to_semiContext var1);

   Object visitAssignment_statement(PlSqlParser.Assignment_statementContext var1);

   Object visitContinue_statement(PlSqlParser.Continue_statementContext var1);

   Object visitExit_statement(PlSqlParser.Exit_statementContext var1);

   Object visitGoto_statement(PlSqlParser.Goto_statementContext var1);

   Object visitIf_statement(PlSqlParser.If_statementContext var1);

   Object visitElsif_part(PlSqlParser.Elsif_partContext var1);

   Object visitElse_part(PlSqlParser.Else_partContext var1);

   Object visitLoop_statement(PlSqlParser.Loop_statementContext var1);

   Object visitCursor_loop_param(PlSqlParser.Cursor_loop_paramContext var1);

   Object visitForall_statement(PlSqlParser.Forall_statementContext var1);

   Object visitBounds_clause(PlSqlParser.Bounds_clauseContext var1);

   Object visitBetween_bound(PlSqlParser.Between_boundContext var1);

   Object visitLower_bound(PlSqlParser.Lower_boundContext var1);

   Object visitUpper_bound(PlSqlParser.Upper_boundContext var1);

   Object visitNull_statement(PlSqlParser.Null_statementContext var1);

   Object visitRaise_statement(PlSqlParser.Raise_statementContext var1);

   Object visitReturn_statement(PlSqlParser.Return_statementContext var1);

   Object visitFunction_call(PlSqlParser.Function_callContext var1);

   Object visitProcedure_call(PlSqlParser.Procedure_callContext var1);

   Object visitPipe_row_statement(PlSqlParser.Pipe_row_statementContext var1);

   Object visitBody(PlSqlParser.BodyContext var1);

   Object visitException_handler(PlSqlParser.Exception_handlerContext var1);

   Object visitTrigger_block(PlSqlParser.Trigger_blockContext var1);

   Object visitBlock(PlSqlParser.BlockContext var1);

   Object visitSql_statement(PlSqlParser.Sql_statementContext var1);

   Object visitExecute_immediate(PlSqlParser.Execute_immediateContext var1);

   Object visitDynamic_returning_clause(PlSqlParser.Dynamic_returning_clauseContext var1);

   Object visitData_manipulation_language_statements(PlSqlParser.Data_manipulation_language_statementsContext var1);

   Object visitCursor_manipulation_statements(PlSqlParser.Cursor_manipulation_statementsContext var1);

   Object visitClose_statement(PlSqlParser.Close_statementContext var1);

   Object visitOpen_statement(PlSqlParser.Open_statementContext var1);

   Object visitFetch_statement(PlSqlParser.Fetch_statementContext var1);

   Object visitOpen_for_statement(PlSqlParser.Open_for_statementContext var1);

   Object visitTransaction_control_statements(PlSqlParser.Transaction_control_statementsContext var1);

   Object visitSet_transaction_command(PlSqlParser.Set_transaction_commandContext var1);

   Object visitSet_constraint_command(PlSqlParser.Set_constraint_commandContext var1);

   Object visitCommit_statement(PlSqlParser.Commit_statementContext var1);

   Object visitWrite_clause(PlSqlParser.Write_clauseContext var1);

   Object visitRollback_statement(PlSqlParser.Rollback_statementContext var1);

   Object visitSavepoint_statement(PlSqlParser.Savepoint_statementContext var1);

   Object visitExplain_statement(PlSqlParser.Explain_statementContext var1);

   Object visitSelect_only_statement(PlSqlParser.Select_only_statementContext var1);

   Object visitSelect_statement(PlSqlParser.Select_statementContext var1);

   Object visitSubquery_factoring_clause(PlSqlParser.Subquery_factoring_clauseContext var1);

   Object visitFactoring_element(PlSqlParser.Factoring_elementContext var1);

   Object visitSearch_clause(PlSqlParser.Search_clauseContext var1);

   Object visitCycle_clause(PlSqlParser.Cycle_clauseContext var1);

   Object visitSubquery(PlSqlParser.SubqueryContext var1);

   Object visitSubquery_basic_elements(PlSqlParser.Subquery_basic_elementsContext var1);

   Object visitSubquery_operation_part(PlSqlParser.Subquery_operation_partContext var1);

   Object visitQuery_block(PlSqlParser.Query_blockContext var1);

   Object visitSelected_list(PlSqlParser.Selected_listContext var1);

   Object visitFrom_clause(PlSqlParser.From_clauseContext var1);

   Object visitSelect_list_elements(PlSqlParser.Select_list_elementsContext var1);

   Object visitTable_ref_list(PlSqlParser.Table_ref_listContext var1);

   Object visitTable_ref(PlSqlParser.Table_refContext var1);

   Object visitTable_ref_aux(PlSqlParser.Table_ref_auxContext var1);

   Object visitTable_ref_aux_internal_one(PlSqlParser.Table_ref_aux_internal_oneContext var1);

   Object visitTable_ref_aux_internal_two(PlSqlParser.Table_ref_aux_internal_twoContext var1);

   Object visitTable_ref_aux_internal_three(PlSqlParser.Table_ref_aux_internal_threeContext var1);

   Object visitJoin_clause(PlSqlParser.Join_clauseContext var1);

   Object visitJoin_on_part(PlSqlParser.Join_on_partContext var1);

   Object visitJoin_using_part(PlSqlParser.Join_using_partContext var1);

   Object visitOuter_join_type(PlSqlParser.Outer_join_typeContext var1);

   Object visitQuery_partition_clause(PlSqlParser.Query_partition_clauseContext var1);

   Object visitFlashback_query_clause(PlSqlParser.Flashback_query_clauseContext var1);

   Object visitPivot_clause(PlSqlParser.Pivot_clauseContext var1);

   Object visitPivot_element(PlSqlParser.Pivot_elementContext var1);

   Object visitPivot_for_clause(PlSqlParser.Pivot_for_clauseContext var1);

   Object visitPivot_in_clause(PlSqlParser.Pivot_in_clauseContext var1);

   Object visitPivot_in_clause_element(PlSqlParser.Pivot_in_clause_elementContext var1);

   Object visitPivot_in_clause_elements(PlSqlParser.Pivot_in_clause_elementsContext var1);

   Object visitUnpivot_clause(PlSqlParser.Unpivot_clauseContext var1);

   Object visitUnpivot_in_clause(PlSqlParser.Unpivot_in_clauseContext var1);

   Object visitUnpivot_in_elements(PlSqlParser.Unpivot_in_elementsContext var1);

   Object visitHierarchical_query_clause(PlSqlParser.Hierarchical_query_clauseContext var1);

   Object visitStart_part(PlSqlParser.Start_partContext var1);

   Object visitGroup_by_clause(PlSqlParser.Group_by_clauseContext var1);

   Object visitGroup_by_elements(PlSqlParser.Group_by_elementsContext var1);

   Object visitRollup_cube_clause(PlSqlParser.Rollup_cube_clauseContext var1);

   Object visitGrouping_sets_clause(PlSqlParser.Grouping_sets_clauseContext var1);

   Object visitGrouping_sets_elements(PlSqlParser.Grouping_sets_elementsContext var1);

   Object visitHaving_clause(PlSqlParser.Having_clauseContext var1);

   Object visitModel_clause(PlSqlParser.Model_clauseContext var1);

   Object visitCell_reference_options(PlSqlParser.Cell_reference_optionsContext var1);

   Object visitReturn_rows_clause(PlSqlParser.Return_rows_clauseContext var1);

   Object visitReference_model(PlSqlParser.Reference_modelContext var1);

   Object visitMain_model(PlSqlParser.Main_modelContext var1);

   Object visitModel_column_clauses(PlSqlParser.Model_column_clausesContext var1);

   Object visitModel_column_partition_part(PlSqlParser.Model_column_partition_partContext var1);

   Object visitModel_column_list(PlSqlParser.Model_column_listContext var1);

   Object visitModel_column(PlSqlParser.Model_columnContext var1);

   Object visitModel_rules_clause(PlSqlParser.Model_rules_clauseContext var1);

   Object visitModel_rules_part(PlSqlParser.Model_rules_partContext var1);

   Object visitModel_rules_element(PlSqlParser.Model_rules_elementContext var1);

   Object visitCell_assignment(PlSqlParser.Cell_assignmentContext var1);

   Object visitModel_iterate_clause(PlSqlParser.Model_iterate_clauseContext var1);

   Object visitUntil_part(PlSqlParser.Until_partContext var1);

   Object visitOrder_by_clause(PlSqlParser.Order_by_clauseContext var1);

   Object visitOrder_by_elements(PlSqlParser.Order_by_elementsContext var1);

   Object visitOffset_clause(PlSqlParser.Offset_clauseContext var1);

   Object visitFetch_clause(PlSqlParser.Fetch_clauseContext var1);

   Object visitFor_update_clause(PlSqlParser.For_update_clauseContext var1);

   Object visitFor_update_of_part(PlSqlParser.For_update_of_partContext var1);

   Object visitFor_update_options(PlSqlParser.For_update_optionsContext var1);

   Object visitUpdate_statement(PlSqlParser.Update_statementContext var1);

   Object visitUpdate_set_clause(PlSqlParser.Update_set_clauseContext var1);

   Object visitColumn_based_update_set_clause(PlSqlParser.Column_based_update_set_clauseContext var1);

   Object visitDelete_statement(PlSqlParser.Delete_statementContext var1);

   Object visitInsert_statement(PlSqlParser.Insert_statementContext var1);

   Object visitSingle_table_insert(PlSqlParser.Single_table_insertContext var1);

   Object visitMulti_table_insert(PlSqlParser.Multi_table_insertContext var1);

   Object visitMulti_table_element(PlSqlParser.Multi_table_elementContext var1);

   Object visitConditional_insert_clause(PlSqlParser.Conditional_insert_clauseContext var1);

   Object visitConditional_insert_when_part(PlSqlParser.Conditional_insert_when_partContext var1);

   Object visitConditional_insert_else_part(PlSqlParser.Conditional_insert_else_partContext var1);

   Object visitInsert_into_clause(PlSqlParser.Insert_into_clauseContext var1);

   Object visitValues_clause(PlSqlParser.Values_clauseContext var1);

   Object visitMerge_statement(PlSqlParser.Merge_statementContext var1);

   Object visitMerge_update_clause(PlSqlParser.Merge_update_clauseContext var1);

   Object visitMerge_element(PlSqlParser.Merge_elementContext var1);

   Object visitMerge_update_delete_part(PlSqlParser.Merge_update_delete_partContext var1);

   Object visitMerge_insert_clause(PlSqlParser.Merge_insert_clauseContext var1);

   Object visitSelected_tableview(PlSqlParser.Selected_tableviewContext var1);

   Object visitLock_table_statement(PlSqlParser.Lock_table_statementContext var1);

   Object visitWait_nowait_part(PlSqlParser.Wait_nowait_partContext var1);

   Object visitLock_table_element(PlSqlParser.Lock_table_elementContext var1);

   Object visitLock_mode(PlSqlParser.Lock_modeContext var1);

   Object visitGeneral_table_ref(PlSqlParser.General_table_refContext var1);

   Object visitStatic_returning_clause(PlSqlParser.Static_returning_clauseContext var1);

   Object visitError_logging_clause(PlSqlParser.Error_logging_clauseContext var1);

   Object visitError_logging_into_part(PlSqlParser.Error_logging_into_partContext var1);

   Object visitError_logging_reject_part(PlSqlParser.Error_logging_reject_partContext var1);

   Object visitDml_table_expression_clause(PlSqlParser.Dml_table_expression_clauseContext var1);

   Object visitTable_collection_expression(PlSqlParser.Table_collection_expressionContext var1);

   Object visitSubquery_restriction_clause(PlSqlParser.Subquery_restriction_clauseContext var1);

   Object visitSample_clause(PlSqlParser.Sample_clauseContext var1);

   Object visitSeed_part(PlSqlParser.Seed_partContext var1);

   Object visitCondition(PlSqlParser.ConditionContext var1);

   Object visitJson_condition(PlSqlParser.Json_conditionContext var1);

   Object visitExpressions(PlSqlParser.ExpressionsContext var1);

   Object visitExpression(PlSqlParser.ExpressionContext var1);

   Object visitCursor_expression(PlSqlParser.Cursor_expressionContext var1);

   Object visitLogical_expression(PlSqlParser.Logical_expressionContext var1);

   Object visitUnary_logical_expression(PlSqlParser.Unary_logical_expressionContext var1);

   Object visitLogical_operation(PlSqlParser.Logical_operationContext var1);

   Object visitMultiset_expression(PlSqlParser.Multiset_expressionContext var1);

   Object visitRelational_expression(PlSqlParser.Relational_expressionContext var1);

   Object visitCompound_expression(PlSqlParser.Compound_expressionContext var1);

   Object visitRelational_operator(PlSqlParser.Relational_operatorContext var1);

   Object visitIn_elements(PlSqlParser.In_elementsContext var1);

   Object visitBetween_elements(PlSqlParser.Between_elementsContext var1);

   Object visitConcatenation(PlSqlParser.ConcatenationContext var1);

   Object visitInterval_expression(PlSqlParser.Interval_expressionContext var1);

   Object visitModel_expression(PlSqlParser.Model_expressionContext var1);

   Object visitModel_expression_element(PlSqlParser.Model_expression_elementContext var1);

   Object visitSingle_column_for_loop(PlSqlParser.Single_column_for_loopContext var1);

   Object visitMulti_column_for_loop(PlSqlParser.Multi_column_for_loopContext var1);

   Object visitUnary_expression(PlSqlParser.Unary_expressionContext var1);

   Object visitCase_statement(PlSqlParser.Case_statementContext var1);

   Object visitSimple_case_statement(PlSqlParser.Simple_case_statementContext var1);

   Object visitSimple_case_when_part(PlSqlParser.Simple_case_when_partContext var1);

   Object visitSearched_case_statement(PlSqlParser.Searched_case_statementContext var1);

   Object visitSearched_case_when_part(PlSqlParser.Searched_case_when_partContext var1);

   Object visitCase_else_part(PlSqlParser.Case_else_partContext var1);

   Object visitAtom(PlSqlParser.AtomContext var1);

   Object visitQuantified_expression(PlSqlParser.Quantified_expressionContext var1);

   Object visitString_function(PlSqlParser.String_functionContext var1);

   Object visitStandard_function(PlSqlParser.Standard_functionContext var1);

   Object visitLiteral(PlSqlParser.LiteralContext var1);

   Object visitPartition_literal(PlSqlParser.Partition_literalContext var1);

   Object visitNumeric_function_wrapper(PlSqlParser.Numeric_function_wrapperContext var1);

   Object visitNumeric_function(PlSqlParser.Numeric_functionContext var1);

   Object visitListagg_overflow_clause(PlSqlParser.Listagg_overflow_clauseContext var1);

   Object visitOther_function(PlSqlParser.Other_functionContext var1);

   Object visitOver_clause_keyword(PlSqlParser.Over_clause_keywordContext var1);

   Object visitWithin_or_over_clause_keyword(PlSqlParser.Within_or_over_clause_keywordContext var1);

   Object visitStandard_prediction_function_keyword(PlSqlParser.Standard_prediction_function_keywordContext var1);

   Object visitOver_clause(PlSqlParser.Over_clauseContext var1);

   Object visitWindowing_clause(PlSqlParser.Windowing_clauseContext var1);

   Object visitWindowing_type(PlSqlParser.Windowing_typeContext var1);

   Object visitWindowing_elements(PlSqlParser.Windowing_elementsContext var1);

   Object visitUsing_clause(PlSqlParser.Using_clauseContext var1);

   Object visitUsing_element(PlSqlParser.Using_elementContext var1);

   Object visitCollect_order_by_part(PlSqlParser.Collect_order_by_partContext var1);

   Object visitWithin_or_over_part(PlSqlParser.Within_or_over_partContext var1);

   Object visitCost_matrix_clause(PlSqlParser.Cost_matrix_clauseContext var1);

   Object visitXml_passing_clause(PlSqlParser.Xml_passing_clauseContext var1);

   Object visitXml_attributes_clause(PlSqlParser.Xml_attributes_clauseContext var1);

   Object visitXml_namespaces_clause(PlSqlParser.Xml_namespaces_clauseContext var1);

   Object visitXml_table_column(PlSqlParser.Xml_table_columnContext var1);

   Object visitXml_general_default_part(PlSqlParser.Xml_general_default_partContext var1);

   Object visitXml_multiuse_expression_element(PlSqlParser.Xml_multiuse_expression_elementContext var1);

   Object visitXmlroot_param_version_part(PlSqlParser.Xmlroot_param_version_partContext var1);

   Object visitXmlroot_param_standalone_part(PlSqlParser.Xmlroot_param_standalone_partContext var1);

   Object visitXmlserialize_param_enconding_part(PlSqlParser.Xmlserialize_param_enconding_partContext var1);

   Object visitXmlserialize_param_version_part(PlSqlParser.Xmlserialize_param_version_partContext var1);

   Object visitXmlserialize_param_ident_part(PlSqlParser.Xmlserialize_param_ident_partContext var1);

   Object visitSql_plus_command(PlSqlParser.Sql_plus_commandContext var1);

   Object visitWhenever_command(PlSqlParser.Whenever_commandContext var1);

   Object visitSet_command(PlSqlParser.Set_commandContext var1);

   Object visitPartition_extension_clause(PlSqlParser.Partition_extension_clauseContext var1);

   Object visitColumn_alias(PlSqlParser.Column_aliasContext var1);

   Object visitTable_alias(PlSqlParser.Table_aliasContext var1);

   Object visitWhere_clause(PlSqlParser.Where_clauseContext var1);

   Object visitInto_clause(PlSqlParser.Into_clauseContext var1);

   Object visitXml_column_name(PlSqlParser.Xml_column_nameContext var1);

   Object visitCost_class_name(PlSqlParser.Cost_class_nameContext var1);

   Object visitAttribute_name(PlSqlParser.Attribute_nameContext var1);

   Object visitSavepoint_name(PlSqlParser.Savepoint_nameContext var1);

   Object visitRollback_segment_name(PlSqlParser.Rollback_segment_nameContext var1);

   Object visitTable_var_name(PlSqlParser.Table_var_nameContext var1);

   Object visitSchema_name(PlSqlParser.Schema_nameContext var1);

   Object visitRoutine_name(PlSqlParser.Routine_nameContext var1);

   Object visitPackage_name(PlSqlParser.Package_nameContext var1);

   Object visitImplementation_type_name(PlSqlParser.Implementation_type_nameContext var1);

   Object visitParameter_name(PlSqlParser.Parameter_nameContext var1);

   Object visitReference_model_name(PlSqlParser.Reference_model_nameContext var1);

   Object visitMain_model_name(PlSqlParser.Main_model_nameContext var1);

   Object visitContainer_tableview_name(PlSqlParser.Container_tableview_nameContext var1);

   Object visitAggregate_function_name(PlSqlParser.Aggregate_function_nameContext var1);

   Object visitQuery_name(PlSqlParser.Query_nameContext var1);

   Object visitGrantee_name(PlSqlParser.Grantee_nameContext var1);

   Object visitRole_name(PlSqlParser.Role_nameContext var1);

   Object visitConstraint_name(PlSqlParser.Constraint_nameContext var1);

   Object visitLabel_name(PlSqlParser.Label_nameContext var1);

   Object visitType_name(PlSqlParser.Type_nameContext var1);

   Object visitSequence_name(PlSqlParser.Sequence_nameContext var1);

   Object visitException_name(PlSqlParser.Exception_nameContext var1);

   Object visitFunction_name(PlSqlParser.Function_nameContext var1);

   Object visitProcedure_name(PlSqlParser.Procedure_nameContext var1);

   Object visitTrigger_name(PlSqlParser.Trigger_nameContext var1);

   Object visitVariable_name(PlSqlParser.Variable_nameContext var1);

   Object visitIndex_name(PlSqlParser.Index_nameContext var1);

   Object visitCursor_name(PlSqlParser.Cursor_nameContext var1);

   Object visitRecord_name(PlSqlParser.Record_nameContext var1);

   Object visitCollection_name(PlSqlParser.Collection_nameContext var1);

   Object visitLink_name(PlSqlParser.Link_nameContext var1);

   Object visitColumn_name(PlSqlParser.Column_nameContext var1);

   Object visitRecycle_bin_tableview_name(PlSqlParser.Recycle_bin_tableview_nameContext var1);

   Object visitTableview_name(PlSqlParser.Tableview_nameContext var1);

   Object visitXmltable(PlSqlParser.XmltableContext var1);

   Object visitChar_set_name(PlSqlParser.Char_set_nameContext var1);

   Object visitSynonym_name(PlSqlParser.Synonym_nameContext var1);

   Object visitSchema_object_name(PlSqlParser.Schema_object_nameContext var1);

   Object visitDir_object_name(PlSqlParser.Dir_object_nameContext var1);

   Object visitUser_object_name(PlSqlParser.User_object_nameContext var1);

   Object visitGrant_object_name(PlSqlParser.Grant_object_nameContext var1);

   Object visitColumn_list(PlSqlParser.Column_listContext var1);

   Object visitParen_column_list(PlSqlParser.Paren_column_listContext var1);

   Object visitKeep_clause(PlSqlParser.Keep_clauseContext var1);

   Object visitFunction_argument(PlSqlParser.Function_argumentContext var1);

   Object visitFunction_argument_analytic(PlSqlParser.Function_argument_analyticContext var1);

   Object visitFunction_argument_modeling(PlSqlParser.Function_argument_modelingContext var1);

   Object visitRespect_or_ignore_nulls(PlSqlParser.Respect_or_ignore_nullsContext var1);

   Object visitArgument(PlSqlParser.ArgumentContext var1);

   Object visitType_spec(PlSqlParser.Type_specContext var1);

   Object visitDatatype(PlSqlParser.DatatypeContext var1);

   Object visitPrecision_part(PlSqlParser.Precision_partContext var1);

   Object visitCharacter_varying(PlSqlParser.Character_varyingContext var1);

   Object visitChar_varying(PlSqlParser.Char_varyingContext var1);

   Object visitNchar_varying(PlSqlParser.Nchar_varyingContext var1);

   Object visitNational_character_varying(PlSqlParser.National_character_varyingContext var1);

   Object visitNational_character(PlSqlParser.National_characterContext var1);

   Object visitNational_char_varying(PlSqlParser.National_char_varyingContext var1);

   Object visitNational_char(PlSqlParser.National_charContext var1);

   Object visitNative_datatype_element(PlSqlParser.Native_datatype_elementContext var1);

   Object visitBind_variable(PlSqlParser.Bind_variableContext var1);

   Object visitGeneral_element(PlSqlParser.General_elementContext var1);

   Object visitGeneral_element_part(PlSqlParser.General_element_partContext var1);

   Object visitTable_element(PlSqlParser.Table_elementContext var1);

   Object visitObject_privilege(PlSqlParser.Object_privilegeContext var1);

   Object visitSystem_privilege(PlSqlParser.System_privilegeContext var1);

   Object visitConstant(PlSqlParser.ConstantContext var1);

   Object visitNumeric(PlSqlParser.NumericContext var1);

   Object visitNumeric_negative(PlSqlParser.Numeric_negativeContext var1);

   Object visitQuoted_string(PlSqlParser.Quoted_stringContext var1);

   Object visitIdentifier(PlSqlParser.IdentifierContext var1);

   Object visitId_expression(PlSqlParser.Id_expressionContext var1);

   Object visitOuter_join_sign(PlSqlParser.Outer_join_signContext var1);

   Object visitRegular_id(PlSqlParser.Regular_idContext var1);

   Object visitNon_reserved_keywords_in_12c(PlSqlParser.Non_reserved_keywords_in_12cContext var1);

   Object visitNon_reserved_keywords_pre12c(PlSqlParser.Non_reserved_keywords_pre12cContext var1);

   Object visitString_function_name(PlSqlParser.String_function_nameContext var1);

   Object visitNumeric_function_name(PlSqlParser.Numeric_function_nameContext var1);
}
