package com.teng.ainocode.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.teng.ainocode.model.entity.User;
import com.teng.ainocode.mapper.UserMapper;
import com.teng.ainocode.service.UserService;
import org.springframework.stereotype.Service;

/**
 * 用户 服务层实现。
 *
 * @author ~teng~
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User>  implements UserService {

}
