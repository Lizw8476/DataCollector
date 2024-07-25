package com.streamsets.lib.security.acl;

import com.streamsets.lib.security.acl.dto.Acl;
import com.streamsets.lib.security.acl.dto.Action;
import com.streamsets.lib.security.acl.dto.Permission;
import com.streamsets.lib.security.acl.dto.ResourceType;
import com.streamsets.lib.security.acl.dto.SubjectType;
import com.streamsets.lib.security.acl.json.AclJson;
import com.streamsets.lib.security.acl.json.ActionJson;
import com.streamsets.lib.security.acl.json.PermissionJson;
import com.streamsets.lib.security.acl.json.ResourceTypeJson;
import com.streamsets.lib.security.acl.json.SubjectTypeJson;
import fr.xebia.extras.selma.Mapper;
import fr.xebia.extras.selma.Selma;
import java.util.List;

@Mapper
public abstract class AclDtoJsonMapper {
   public static final AclDtoJsonMapper INSTANCE = (AclDtoJsonMapper)Selma.builder(AclDtoJsonMapper.class).build();

   public abstract AclJson toAclJson(Acl var1);

   public abstract Acl asAclDto(AclJson var1);

   public abstract Acl cloneAcl(Acl var1);

   public abstract ActionJson toActionJson(Action var1);

   public abstract Action asActionDto(ActionJson var1);

   public abstract PermissionJson toPermissionJson(Permission var1);

   public abstract Permission asPermissionDto(PermissionJson var1);

   public abstract List toPermissionsJson(List var1);

   public abstract List asPermissionsDto(List var1);

   public abstract ResourceTypeJson toResourceTypeJson(ResourceType var1);

   public abstract ResourceType asResourceTypeDto(ResourceTypeJson var1);

   public abstract SubjectTypeJson toSubjectTypeJson(SubjectType var1);

   public abstract SubjectType asSubjectTypeDto(SubjectTypeJson var1);
}
