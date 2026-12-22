package com.shopaholic;

public enum Gadget {
   AIR_CONDITIONER("air_conditioner", "Кондиционер", "Air Conditioner", 0, 3000, "Морозит так, что всё вокруг в снегу. Сам превращается в ледышку."),
   SPINNER("spinner", "Спиннер", "Fidget Spinner", 0, 500, "Держи ПКМ: раскрутишься так, что начнёшь вертеться и взлетишь!"),
   VACUUM("vacuum", "Пылесос", "Vacuum Cleaner", 30, 2500, "Засасывает всё вокруг, включая жителей деревни."),
   MICROWAVE("microwave", "Микроволновка", "Microwave", 20, 3500, "Сырая еда в другой руке: греет и удваивает порцию."),
   HAIRDRYER("hairdryer", "Фен", "Hair Dryer", 15, 1200, "Высушивает озёра в радиусе 6 блоков."),
   FAN("fan", "Вентилятор", "Fan", 25, 1500, "Режим вертолёта: крутишься, взлетаешь, плавно падаешь."),
   IRON("iron", "Утюг", "Iron", 20, 1800, "Разглаживает траву и листву. Чинит вещь в другой руке."),
   FRIDGE("mini_fridge", "Мини-холодильник", "Mini Fridge", 8, 2500, "Ночной жор: сыт на 100%. Внутри пусто... или торт."),
   COFFEE("coffee_machine", "Кофемашина", "Coffee Machine", 12, 2000, "Кофеиновый спринт: летишь вперёд как ракета."),
   LAMP("lamp", "Настольная лампа", "Desk Lamp", 10, 1000, "Такая яркая, что все мобы слепнут."),
   HUMIDIFIER("humidifier", "Увлажнитель", "Humidifier", 10, 2200, "Включает тропический ливень."),
   SPEAKER("speaker", "Колонка", "Speaker", 20, 6000, "Дроп баса: все вокруг подпрыгивают в такт."),
   TV("tv", "Телевизор", "TV", 10, 8000, "Реклама! Все мобы залипли и не двигаются."),
   CONSOLE("console", "Игровая приставка", "Game Console", 6, 12000, "Konami-код: куча дополнительных жизней."),
   DRONE("drone", "Дрон-доставка", "Delivery Drone", 15, 9000, "Улетает за добычей и возвращается с товаром."),
   WASHER("washing_machine", "Стиралка", "Washing Machine", 6, 5000, "Стирка на 90: снимает эффекты, овцы становятся белыми.");

   public final String id;
   public final String ruName;
   public final String enName;
   public final int durability;
   public final int price;
   public final String description;

   private Gadget(String id, String ruName, String enName, int durability, int price, String description) {
      this.id = id;
      this.ruName = ruName;
      this.enName = enName;
      this.durability = durability;
      this.price = price;
      this.description = description;
   }
}
