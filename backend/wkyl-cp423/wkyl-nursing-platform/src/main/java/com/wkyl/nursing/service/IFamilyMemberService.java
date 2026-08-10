package com.wkyl.nursing.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.wkyl.nursing.domain.FamilyMember;
import com.wkyl.nursing.dto.BindElderRequest;
import com.wkyl.nursing.dto.UserLoginRequestDto;
import com.wkyl.nursing.vo.FamilyElderVo;
import com.wkyl.nursing.vo.LoginVo;

import java.util.List;

/**
 * 老人家属Service接口
 *
 * @author itheima
 */
public interface IFamilyMemberService extends IService<FamilyMember> {

    /**
     * 微信登录
     */
    LoginVo login(UserLoginRequestDto userLoginRequestDto);

    /**
     * 绑定家人（验证老人信息并创建绑定关系）
     */
    void bindElder(Long familyMemberId, BindElderRequest request);

    /**
     * 查询已绑定的家人列表
     */
    List<FamilyElderVo> getElderList(Long familyMemberId);

    /**
     * 解绑家人（删除绑定关系）
     */
    void unbindElder(Long familyMemberId, Long relationId);
}
