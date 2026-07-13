package com.zzyl.nursing.service.impl;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.common.utils.StringUtils;
import com.zzyl.nursing.domain.Elder;
import com.zzyl.nursing.domain.FamilyElderRelation;
import com.zzyl.nursing.domain.FamilyMember;
import com.zzyl.nursing.dto.BindElderRequest;
import com.zzyl.nursing.dto.UserLoginRequestDto;
import com.zzyl.nursing.mapper.ElderMapper;
import com.zzyl.nursing.mapper.FamilyElderRelationMapper;
import com.zzyl.nursing.mapper.FamilyMemberMapper;
import com.zzyl.nursing.service.IFamilyMemberService;
import com.zzyl.nursing.service.WechatService;
import com.zzyl.nursing.vo.FamilyElderVo;
import com.zzyl.nursing.vo.LoginVo;
import com.zzyl.framework.web.service.TokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 老人家属Service业务层处理
 *
 * @author itheima
 */
@Service
public class FamilyMemberServiceImpl extends ServiceImpl<FamilyMemberMapper, FamilyMember> implements IFamilyMemberService {

    @Autowired
    private WechatService wechatService;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private ElderMapper elderMapper;

    @Autowired
    private FamilyElderRelationMapper relationMapper;

    static List<String> DEFAULT_NICKNAME_PREFIX = CollUtil.newArrayList(
            "生活更美好",
            "大桔大利",
            "日富一日",
            "好柿开花",
            "柿柿如意",
            "一椰暴富",
            "大柚所为",
            "杨梅吐气",
            "天生荔枝"
    );

    @Override
    public LoginVo login(UserLoginRequestDto userLoginRequestDto) {
        String openId = wechatService.getOpenid(userLoginRequestDto.getCode());

        FamilyMember familyMember = getOne(Wrappers.<FamilyMember>lambdaQuery(FamilyMember.class)
                .eq(FamilyMember::getOpenId, openId));

        if (ObjectUtil.isEmpty(familyMember)) {
            familyMember = FamilyMember.builder().openId(openId).build();
        }

        String phone = wechatService.getPhone(userLoginRequestDto.getPhoneCode());
        saveOrUpdateFamilyMember(familyMember, phone);

        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", familyMember.getId());
        claims.put("nickName", familyMember.getName());

        String token = tokenService.createToken(claims);
        LoginVo loginVo = new LoginVo();
        loginVo.setToken(token);
        loginVo.setNickName(familyMember.getName());
        return loginVo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindElder(Long familyMemberId, BindElderRequest request) {
        // 查找老人
        List<Elder> elders = elderMapper.selectList(
                Wrappers.<Elder>lambdaQuery(Elder.class)
                        .eq(Elder::getName, request.getName())
                        .eq(Elder::getIdCardNo, request.getIdCard())
        );

        if (elders.isEmpty()) {
            throw new RuntimeException("未找到该老人信息，请核实姓名和身份证号");
        }

        Elder elder = elders.get(0);

        // 检查是否已绑定
        Long count = relationMapper.selectCount(
                Wrappers.<FamilyElderRelation>lambdaQuery(FamilyElderRelation.class)
                        .eq(FamilyElderRelation::getFamilyMemberId, familyMemberId)
                        .eq(FamilyElderRelation::getElderId, elder.getId())
        );

        if (count > 0) {
            throw new RuntimeException("该老人已绑定，请勿重复绑定");
        }

        // 创建绑定
        FamilyElderRelation relation = FamilyElderRelation.builder()
                .familyMemberId(familyMemberId)
                .elderId(elder.getId())
                .remark(request.getRemark())
                .createTime(new Date())
                .build();

        relationMapper.insert(relation);
    }

    @Override
    public List<FamilyElderVo> getElderList(Long familyMemberId) {
        // 查询该家属的所有绑定关系
        List<FamilyElderRelation> relations = relationMapper.selectList(
                Wrappers.<FamilyElderRelation>lambdaQuery(FamilyElderRelation.class)
                        .eq(FamilyElderRelation::getFamilyMemberId, familyMemberId)
                        .orderByDesc(FamilyElderRelation::getCreateTime)
        );

        if (relations.isEmpty()) {
            return new ArrayList<>();
        }

        // 获取所有关联的老人ID
        List<Long> elderIds = relations.stream()
                .map(FamilyElderRelation::getElderId)
                .collect(Collectors.toList());

        // 批量查询老人信息
        List<Elder> elders = elderMapper.selectList(
                Wrappers.<Elder>lambdaQuery(Elder.class)
                        .in(Elder::getId, elderIds)
        );

        // 构建 elderId -> Elder 的映射
        Map<Long, Elder> elderMap = elders.stream()
                .collect(Collectors.toMap(Elder::getId, e -> e));

        // 组装返回结果
        List<FamilyElderVo> result = new ArrayList<>();
        for (FamilyElderRelation relation : relations) {
            Elder elder = elderMap.get(relation.getElderId());
            if (elder == null) continue;

            FamilyElderVo vo = FamilyElderVo.builder()
                    .mid(String.valueOf(relation.getId()))
                    .mremark(relation.getRemark())
                    .elderId(String.valueOf(elder.getId()))
                    .name(elder.getName())
                    .image(elder.getImage())
                    .bedNumber(elder.getBedNumber())
                    .typeName("")  // 房型需要额外JOIN，暂时留空
                    .iotId(null)   // IoT设备需要额外查询，暂时留空
                    .deviceName(null)
                    .productKey(null)
                    .build();
            result.add(vo);
        }

        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbindElder(Long familyMemberId, Long relationId) {
        // 验证关系属于当前用户，防止越权解绑
        FamilyElderRelation relation = relationMapper.selectOne(
                Wrappers.<FamilyElderRelation>lambdaQuery(FamilyElderRelation.class)
                        .eq(FamilyElderRelation::getId, relationId)
                        .eq(FamilyElderRelation::getFamilyMemberId, familyMemberId)
        );

        if (relation == null) {
            throw new RuntimeException("绑定关系不存在");
        }

        relationMapper.deleteById(relationId);
    }

    private void saveOrUpdateFamilyMember(FamilyMember member, String phone) {
        if (ObjectUtil.notEqual(phone, member.getPhone())) {
            member.setPhone(phone);
        }
        if (ObjectUtil.isNotEmpty(member.getId())) {
            updateById(member);
            return;
        }
        String nickName = DEFAULT_NICKNAME_PREFIX.get((int) (Math.random() * DEFAULT_NICKNAME_PREFIX.size()))
                + StringUtils.substring(member.getPhone(), 7);
        member.setName(nickName);
        save(member);
    }
}
