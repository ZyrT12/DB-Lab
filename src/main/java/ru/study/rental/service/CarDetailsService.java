package ru.study.rental.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.study.rental.repository.CarRepository;
import ru.study.rental.service.RatingDataService.CarCard;
import ru.study.rental.web.NotFoundException;

@Service
public class CarDetailsService {
    private final CarRepository cars;
    public CarDetailsService(CarRepository cars) { this.cars = cars; }
    @Transactional(readOnly = true)
    public CarCard car(Long id) {
        var car = cars.findById(id).orElseThrow(() -> new NotFoundException("Автомобиль не найден: " + id));
        return new CarCard(car.getId(), car.getBrand() + " " + car.getModel(), car.getRegistrationNumber());
    }
}
