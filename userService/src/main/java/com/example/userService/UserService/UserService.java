package com.example.userService.UserService;

import com.example.userService.Dao.UserRepository;
import com.example.userService.Exception.UserNotFoundException;
import com.example.userService.Model.Response;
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



    public Response getUser(Long id) {
        User user = userRepo.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + id));

        Response response = new Response();
        response.setUserId(user.getUserId());
        response.setUsername(user.getUsername());
        return response;
    }


    public Response createUser(User user) {
        user.setPassword(encoder.encode(user.getPassword()));
         userRepo.save(user);
         Response response= new Response();
         response.setUserId(user.getUserId());
         response.setUsername(user.getUsername());
         return response;
    }


    public void deleteUser(Long id) {
        if (!userRepo.existsById(id)) {
            throw new UserNotFoundException("User not found with id: " + id);
        }
        userRepo.deleteById(id);
    }


    public User findByUsername(String username) {
        return userRepo.findByUsername(username);
    }
}
