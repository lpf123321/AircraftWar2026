package edu.hitsz.basic;
public interface Publisher {
    void addObserver(Observer observer);
    void removeObserver(Observer observer);
    void notifyAllObservers();
}