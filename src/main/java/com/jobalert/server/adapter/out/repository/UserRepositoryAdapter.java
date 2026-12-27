package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.mapper.UserEntityMapper;
import com.jobalert.server.domain.exception.UserAlreadyExistsException;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.port.out.UserRepository;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
class UserRepositoryAdapter implements UserRepository {

	private final UserJpaRepository users;
	private final UserEntityMapper mapper;

	UserRepositoryAdapter(UserJpaRepository users, UserEntityMapper mapper) {
		this.users = users;
		this.mapper = mapper;
	}

	@Override
	public Optional<User> findById(Long id) {
		return users.findById(id).map(mapper::toDomain);
	}

	@Override
	public Optional<User> findByIdForUpdate(Long id) {
		return users.findWithLockById(id).map(mapper::toDomain);
	}

	@Override
	public Optional<User> findByGoogleSub(String googleSub) {
		return users.findByGoogleSub(googleSub).map(mapper::toDomain);
	}

	@Override
	public void delete(Long id) {
		users.deleteById(id);
	}

	@Override
	public Optional<Integer> findSessionVersion(Long id) {
		return users.findSessionVersion(id);
	}

	@Override
	public void endSessions(Long id) {
		users.raiseSessionVersion(id);
	}

	@Override
	public User save(User user) {
		try {
			return mapper.toDomain(users.save(mapper.toEntity(user)));
		} catch (DataIntegrityViolationException e) {
			if (user.getId() == null && users.findByGoogleSub(user.getGoogleSub()).isPresent()) {
				throw new UserAlreadyExistsException(e);
			}
			throw e;
		}
	}
}
