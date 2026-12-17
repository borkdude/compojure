(ns compojure.route
  "Functions for defining common types of routes."
  (:require [compojure.response :as response]
            [compojure.core :refer [GET rfn]]
            [ring.util.mime-type :as mime]
            [ring.util.response :refer [file-response resource-response
                                        status content-type]]))

(defn- add-wildcard [^String path]
  (str path (if (.endsWith path "/") "*" "/*")))

(defn- add-mime-type [response path options]
  (if-let [mime-type (mime/ext-mime-type path (:mime-types options {}))]
    (content-type response mime-type)
    response))

(defn files
  "Returns a route for serving static files from a directory.

  Accepts the following options:

  :allow-symlinks?
  : allow symlinks that lead to paths outside the root path (defaults to false)

  :index-files?
  : look for index.* files in directories (defaults to true)

  :mime-types
  : an optional map of file extensions to mime types

  :root
  : the root path where the files are stored, defaults to \"public\""
  ([path]
   (files path {}))
  ([path options]
   (GET (add-wildcard path) {{file-path :*} :route-params}
     (let [options  (merge {:root "public"} options)
           response (file-response file-path options)]
       (if response
         (add-mime-type response (str (:body response)) options))))))

(defn resources
  "Returns a route for serving resources on the classpath.

  Accepts the following options:

  :allow-symlinks?
  : allow symlinks that lead to paths outside the root classpath directories
    (defaults to false)

  :loader
  : resolve the resource using this class loader

  :mime-types
  : an optional map of file extensions to mime types

  :root
  : the root prefix path of the resources, defaults to \"public\""
  ([path]
   (resources path {}))
  ([path options]
   (GET (add-wildcard path) {{resource-path :*} :route-params}
     (let [options (merge {:root "public"} options)]
       (some-> (resource-response resource-path options)
               (add-mime-type resource-path options))))))

(defn not-found
  "Returns a route that always returns a 404 \"Not Found\" response with the
  supplied response body. The response body may be anything accepted by the
  [[response/render]] function."
  [body]
  (fn handler
    ([request]
     (-> (response/render body request)
         (status 404)
         (cond-> (= (:request-method request) :head) (assoc :body nil))))
    ([request respond raise]
     (respond (handler request)))))
