rs.initiate({
  _id: "rs0",
  members: [
    { _id: 0, host: "mongodb-primary:27017", priority: 2 },
    { _id: 1, host: "mongodb-secondary:27017", priority: 1 },
    { _id: 2, host: "mongodb-arbiter:27017", arbiterOnly: true }
  ]
});
