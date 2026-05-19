package com.example.userService.UserService;

import com.example.userService.Dao.UserRepository;
import com.example.userService.Model.User;
import com.example.userService.Model.UserPrincipal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {


    @Autowired
    UserRepository userRepo;


    private BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);



    public User getUser(Long id) {
        return userRepo.findById(id).orElseThrow(()-> new RuntimeException("User Not Found"));
    }


    public User createUser(User user) {
        user.setPassword(encoder.encode(user.getPassword()));
        return userRepo.save(user);
    }


    public void deleteUser(Long id) {
        if(!userRepo.existsById(id))
        {
           throw new RuntimeException("User Not Found");
        }
        userRepo.deleteById(id);
    }


    public User findByUsername(String username) {
        return userRepo.findByUsername(username);
    }
}
