package com.zzyl.nursing.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.zzyl.nursing.domain.FamilyMember;
import com.zzyl.nursing.dto.UserLoginRequestDto;
import com.zzyl.nursing.vo.LoginVo;

/**
 * 老人家属Service接口
 *
 * @author itheima
 */
public interface IFamilyMemberService extends IService<FamilyMember> {

    /**
     * 微信登录
     *
     * @param userLoginRequestDto 登录请求参数
     * @return 登录结果
     */
    LoginVo login(UserLoginRequestDto userLoginRequestDto);
}
